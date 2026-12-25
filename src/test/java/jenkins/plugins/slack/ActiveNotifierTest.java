package jenkins.plugins.slack;

import hudson.model.Cause;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import java.util.List;
import jenkins.plugins.slack.logging.BuildAwareLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.MockBuilder;
import org.jvnet.hudson.test.SleepBuilder;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@WithJenkins
class ActiveNotifierTest {

    private JenkinsRule rule;
    private SlackService slack;
    private ActiveNotifier activeNotifier;

    @BeforeEach
    void setUp(JenkinsRule rule) {
        this.rule = rule;
        slack = mock(SlackService.class);
        SlackNotifier notifier = mock(SlackNotifier.class);
        when(notifier.getNotifyEveryFailure()).thenReturn(true);
        when(notifier.getNotifyBackToNormal()).thenReturn(true);
        when(notifier.getCommitInfoChoice()).thenReturn(CommitInfoChoice.NONE);
        activeNotifier = new ActiveNotifier(
                notifier, build -> slack, mock(BuildAwareLogger.class), mock(TokenExpander.class));
    }

    @Test
    void commitListWhenUpstreamBuildWasDeleted() throws Exception {
        FreeStyleProject upstream = rule.createFreeStyleProject();
        FreeStyleBuild upstreamBuild = rule.buildAndAssertSuccess(upstream);
        FreeStyleBuild build = buildTriggeredBy(upstreamBuild);

        upstreamBuild.delete();

        assertEquals("No Changes.", activeNotifier.getCommitList(build));
    }

    @Test
    void commitListWhenUpstreamProjectWasDeleted() throws Exception {
        FreeStyleProject upstream = rule.createFreeStyleProject();
        FreeStyleBuild build = buildTriggeredBy(rule.buildAndAssertSuccess(upstream));

        upstream.delete();

        assertEquals("No Changes.", activeNotifier.getCommitList(build));
    }

    @Test
    void firstFailureWhenNewerBuildExists() throws Exception {
        FreeStyleProject project = rule.createFreeStyleProject();
        project.setConcurrentBuild(true);
        runBuild(project, Result.SUCCESS);
        FreeStyleBuild firstFailure = runBuild(project, Result.FAILURE);
        runBuild(project, Result.SUCCESS);

        activeNotifier.completed(firstFailure);

        verify(slack).publish(contains("#2 Failure after"), any());
    }

    @Test
    void backToNormalWhenOlderBuildIsRunning() throws Exception {
        FreeStyleProject project = rule.createFreeStyleProject();
        project.setConcurrentBuild(true);
        runBuild(project, Result.SUCCESS);
        runBuild(project, Result.FAILURE);
        runBuild(project, Result.ABORTED);
        project.getBuildersList().replaceBy(List.of(new SleepBuilder(Long.MAX_VALUE)));
        FreeStyleBuild runningBuild = project.scheduleBuild2(0).waitForStart();
        try {
            rule.waitForMessage("Sleeping", runningBuild);

            activeNotifier.completed(runBuild(project, Result.SUCCESS));

            verify(slack).publish(contains("#5 Back to normal after"), any());
        } finally {
            runningBuild.doStop();
            rule.waitForCompletion(runningBuild);
        }
    }

    private FreeStyleBuild runBuild(FreeStyleProject project, Result result) throws Exception {
        project.getBuildersList().replaceBy(List.of(new MockBuilder(result)));
        return rule.buildAndAssertStatus(result, project);
    }

    private FreeStyleBuild buildTriggeredBy(FreeStyleBuild upstreamBuild) throws Exception {
        FreeStyleProject downstream = rule.createFreeStyleProject();
        return rule.assertBuildStatusSuccess(
                downstream.scheduleBuild2(0, new Cause.UpstreamCause(upstreamBuild)));
    }
}

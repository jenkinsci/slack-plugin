package jenkins.plugins.slack;

import hudson.model.Cause;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import jenkins.plugins.slack.logging.BuildAwareLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

@WithJenkins
class ActiveNotifierTest {

    private JenkinsRule rule;
    private ActiveNotifier activeNotifier;

    @BeforeEach
    void setUp(JenkinsRule rule) {
        this.rule = rule;
        activeNotifier = new ActiveNotifier(
                mock(SlackNotifier.class), build -> null, mock(BuildAwareLogger.class), mock(TokenExpander.class));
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

    private FreeStyleBuild buildTriggeredBy(FreeStyleBuild upstreamBuild) throws Exception {
        FreeStyleProject downstream = rule.createFreeStyleProject();
        return rule.assertBuildStatusSuccess(
                downstream.scheduleBuild2(0, new Cause.UpstreamCause(upstreamBuild)));
    }
}

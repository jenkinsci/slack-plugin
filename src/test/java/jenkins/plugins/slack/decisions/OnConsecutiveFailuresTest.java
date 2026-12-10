package jenkins.plugins.slack.decisions;

import hudson.model.Result;
import jenkins.plugins.slack.SlackNotifier;
import jenkins.plugins.slack.logging.BuildAwareLogger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OnConsecutiveFailuresTest {
    @Mock(strictness = Mock.Strictness.LENIENT)
    private Context context;
    @Mock(strictness = Mock.Strictness.LENIENT)
    private SlackNotifier preferences;
    @Mock
    private BuildAwareLogger log;

    @Test
    void shouldMeetConditionOnExactlyThresholdFailures() {
        given(preferences.getNotifyAfterConsecutiveFailures()).willReturn(3);
        given(context.currentResult()).willReturn(Result.FAILURE);
        given(context.consecutiveFailures(4)).willReturn(3);

        assertTrue(new OnConsecutiveFailures(preferences, log).isMetBy(context));
    }

    @Test
    void shouldNotMeetConditionBelowThreshold() {
        given(preferences.getNotifyAfterConsecutiveFailures()).willReturn(3);
        given(context.currentResult()).willReturn(Result.FAILURE);
        given(context.consecutiveFailures(4)).willReturn(2);

        assertFalse(new OnConsecutiveFailures(preferences, log).isMetBy(context));
    }

    @Test
    void shouldNotMeetConditionAboveThreshold() {
        given(preferences.getNotifyAfterConsecutiveFailures()).willReturn(3);
        given(context.currentResult()).willReturn(Result.FAILURE);
        given(context.consecutiveFailures(4)).willReturn(4);

        assertFalse(new OnConsecutiveFailures(preferences, log).isMetBy(context));
    }

    @Test
    void shouldNotMeetConditionIfCurrentIsNotFailure() {
        given(preferences.getNotifyAfterConsecutiveFailures()).willReturn(1);
        given(context.currentResult()).willReturn(Result.UNSTABLE);

        assertFalse(new OnConsecutiveFailures(preferences, log).isMetBy(context));
    }

    @Test
    void shouldNotMeetConditionIfDisabled() {
        given(preferences.getNotifyAfterConsecutiveFailures()).willReturn(0);
        given(context.currentResult()).willReturn(Result.FAILURE);

        assertFalse(new OnConsecutiveFailures(preferences, log).isMetBy(context));
        assertFalse(new OnConsecutiveFailures(preferences, log).userPreferenceMatches());
    }

    @Test
    void shouldMatchPreferenceIfThresholdSet() {
        given(preferences.getNotifyAfterConsecutiveFailures()).willReturn(5);

        assertTrue(new OnConsecutiveFailures(preferences, log).userPreferenceMatches());
    }

    @Test
    void shouldNotifyAndLogWhenThresholdReached() {
        given(preferences.getNotifyAfterConsecutiveFailures()).willReturn(2);
        given(context.currentResult()).willReturn(Result.FAILURE);
        given(context.consecutiveFailures(3)).willReturn(2);
        given(context.currentKey()).willReturn("job #2");

        assertTrue(new OnConsecutiveFailures(preferences, log).test(context));
        verify(log).info(eq("job #2"), contains("OnConsecutiveFailures"));
    }
}

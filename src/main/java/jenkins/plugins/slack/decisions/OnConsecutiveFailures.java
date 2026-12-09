package jenkins.plugins.slack.decisions;

import hudson.model.Result;
import jenkins.plugins.slack.SlackNotifier;
import jenkins.plugins.slack.logging.BuildAwareLogger;

public class OnConsecutiveFailures implements Condition {
    private final SlackNotifier preferences;
    private final BuildAwareLogger log;

    public OnConsecutiveFailures(SlackNotifier preferences, BuildAwareLogger log) {
        this.preferences = preferences;
        this.log = log;
    }

    @Override
    public boolean isMetBy(Context context) {
        int threshold = preferences.getNotifyAfterConsecutiveFailures();
        if (threshold <= 0 || context.currentResult() != Result.FAILURE) {
            return false;
        }
        // Counting one past the threshold tells "exactly N" apart from "more than N",
        // so a failure streak produces a single notification.
        return context.consecutiveFailures(threshold + 1) == threshold;
    }

    @Override
    public boolean userPreferenceMatches() {
        return preferences.getNotifyAfterConsecutiveFailures() > 0;
    }

    @Override
    public BuildAwareLogger log() {
        return log;
    }
}

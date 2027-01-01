package jenkins.plugins.slack.user;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import jenkins.plugins.slack.HttpClient;
import jenkins.plugins.slack.SlackNotifier;
import org.apache.commons.io.IOUtils;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClientStub;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponseStub;
import org.apache.hc.core5.http.HttpStatus;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.jvnet.hudson.test.junit.jupiter.JenkinsSessionExtension;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class SlackUserIdResolverSaveTest {

    @RegisterExtension
    private final JenkinsSessionExtension sessions = new JenkinsSessionExtension();

    @Test
    void configurationIsSavedAfterResolverWasUsed() throws Throwable {
        sessions.then(j -> {
            SlackNotifier.DescriptorImpl slack = j.jenkins.getDescriptorByType(SlackNotifier.DescriptorImpl.class);
            slack.setSlackUserIdResolver(new EmailSlackUserIdResolver());
            slack.save();

            try (CloseableHttpClient client = HttpClient.getCloseableHttpClient(null)) {
                // what a lookup does to the shared resolver
                slack.getSlackUserIdResolver().setAuthToken("secret-token");
                slack.getSlackUserIdResolver().setHttpClient(client);
                slack.setRoom("#changed");
                slack.save();
            }

            String saved = Files.readString(
                    j.jenkins.getRootDir().toPath().resolve(slack.getId() + ".xml"), StandardCharsets.UTF_8);
            assertThat(saved, containsString("#changed"));
            assertThat(saved, not(containsString("secret-token")));
        });
        sessions.then(j -> {
            SlackNotifier.DescriptorImpl slack = j.jenkins.getDescriptorByType(SlackNotifier.DescriptorImpl.class);
            assertEquals("#changed", slack.getRoom());

            EmailSlackUserIdResolver resolver =
                    assertInstanceOf(EmailSlackUserIdResolver.class, slack.getSlackUserIdResolver());
            CloseableHttpResponseStub response = new CloseableHttpResponseStub(HttpStatus.SC_OK);
            response.setEntity(new StringEntity(IOUtils.toString(
                    EmailSlackUserIdResolverTest.class.getResourceAsStream("lookUpByEmailResponseOK.json"), StandardCharsets.UTF_8)));
            CloseableHttpClientStub client = new CloseableHttpClientStub();
            client.setHttpResponse(response.toCloseableHttpResponse());
            resolver.setAuthToken("secret-token");
            resolver.setHttpClient(client);
            assertEquals("W012A3CDE", resolver.resolveUserIdForEmailAddress("spengler@ghostbusters.example.com"));
        });
    }
}

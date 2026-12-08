package com.jobtracker.match;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jobtracker.jobs.JobPosting;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

/** Runs SpringAiJobMatcher against a fake model: checks the prompt we send and how the answer is read and tidied. */
class SpringAiJobMatcherTest {

    /** Stands in for Ollama: records each prompt and answers with fixed text. */
    static class FakeChatModel implements ChatModel {
        final List<Prompt> prompts = new ArrayList<>();
        String answer;

        FakeChatModel(String answer) {
            this.answer = answer;
        }

        @Override
        public ChatResponse call(Prompt prompt) {
            prompts.add(prompt);
            return new ChatResponse(List.of(new Generation(new AssistantMessage(answer))));
        }

        /** Like the real Ollama model: ChatClient starts each request from these options. */
        @Override
        public ChatOptions getOptions() {
            return OllamaChatOptions.builder().model("fake-model").build();
        }
    }

    private static final JobPosting JOB = new JobPosting("job-1", "Java Developer", "Acme", null, "India", "Remote",
            "Full Time", null, null, null, null, null, "Short summary", "https://example.test/job-1", "Himalayas",
            "We need Java, Spring Boot and Kafka. 3+ years of experience.");

    private static SpringAiJobMatcher matcherWith(ChatModel model) {
        var beans = new StaticListableBeanFactory(model == null ? Map.of() : Map.of("chatModel", model));
        return new SpringAiJobMatcher(beans.getBeanProvider(ChatModel.class));
    }

    @Test
    void sendsProfileAndJobAndReadsStructuredAnswer() {
        FakeChatModel model = new FakeChatModel("""
                {
                  "requirements": [
                    {"skill": "Java", "candidateHas": true},
                    {"skill": "Spring Boot", "candidateHas": true},
                    {"skill": "Kafka", "candidateHas": false}
                  ],
                  "summary": ["Builds backend services."],
                  "advice": "Learn Kafka basics."
                }
                """);
        SpringAiJobMatcher matcher = matcherWith(model);

        MatchAnalysis analysis = matcher.analyze("Java and Spring Boot, 1 year", JOB);

        assertThat(matcher.isAvailable()).isTrue();
        assertThat(matcher.modelName()).isEqualTo("fake-model");
        assertThat(analysis.requirements()).extracting(MatchAnalysis.Requirement::skill)
                .containsExactly("Java", "Spring Boot", "Kafka");
        assertThat(analysis.advice()).isEqualTo("Learn Kafka basics.");

        Prompt prompt = model.prompts.getFirst();
        assertThat(prompt.getSystemMessage().getText()).isEqualTo(SpringAiJobMatcher.SYSTEM_PROMPT);
        assertThat(prompt.getUserMessage().getText())
                .contains("Java and Spring Boot, 1 year")
                .contains("Java Developer at Acme")
                .contains("We need Java, Spring Boot and Kafka"); // the full description, not the short summary
        // Structured output: the answer's JSON schema goes to Ollama as its "format" option, not as prompt text.
        OllamaChatOptions options = (OllamaChatOptions) prompt.getOptions();
        assertThat(options.getOutputSchema()).contains("\"requirements\"").contains("\"candidateHas\"");
        assertThat(options.getModel()).isEqualTo("fake-model");
        assertThat(prompt.getUserMessage().getText()).doesNotContain("JSON Schema");
    }

    @Test
    void cleanRemovesBlanksAndDuplicatesAndLimitsLength() {
        List<MatchAnalysis.Requirement> requirements = new ArrayList<>();
        requirements.add(new MatchAnalysis.Requirement(" Java ", true));
        requirements.add(new MatchAnalysis.Requirement("java", false)); // duplicate, different case
        requirements.add(new MatchAnalysis.Requirement("  ", true));
        requirements.add(null);
        for (int i = 1; i <= 10; i++) {
            requirements.add(new MatchAnalysis.Requirement("Skill " + i, false));
        }

        MatchAnalysis cleaned = SpringAiJobMatcher.clean(
                new MatchAnalysis(requirements, List.of("a", " ", "b", "c", "d"), "  "));

        assertThat(cleaned.requirements()).hasSize(SpringAiJobMatcher.MAX_REQUIREMENTS);
        assertThat(cleaned.requirements().getFirst()).isEqualTo(new MatchAnalysis.Requirement("Java", true));
        assertThat(cleaned.summary()).containsExactly("a", "b", "c");
        assertThat(cleaned.advice()).isNull();
    }

    @Test
    void rejectsAnswersWithoutRequirements() {
        assertThatThrownBy(() -> SpringAiJobMatcher.clean(new MatchAnalysis(List.of(), List.of(), null)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> SpringAiJobMatcher.clean(null)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unreadableAnswerThrows() {
        SpringAiJobMatcher matcher = matcherWith(new FakeChatModel("Sorry, I can't help with that."));

        assertThatThrownBy(() -> matcher.analyze("Java", JOB)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void isUnavailableWithoutAModel() {
        SpringAiJobMatcher matcher = matcherWith(null);

        assertThat(matcher.isAvailable()).isFalse();
        assertThatThrownBy(() -> matcher.analyze("Java", JOB)).isInstanceOf(IllegalStateException.class);
    }
}

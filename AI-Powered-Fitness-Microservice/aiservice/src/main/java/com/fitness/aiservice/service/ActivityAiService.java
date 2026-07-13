package com.fitness.aiservice.service;

import com.fitness.aiservice.model.Activity;
import com.fitness.aiservice.model.Recommendation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cglib.core.Local;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ActivityAiService {

    private final GeminiService geminiService;

    public  Recommendation generateRecommendation(Activity activity){
        String prompt = createPromptForActivity(activity);

        String aiResponse = geminiService.getAnswer(prompt);
        log.info("Response from ai: {} ", aiResponse);

        return processAiResponse( activity,  aiResponse);
    }

    private Recommendation processAiResponse(Activity activity, String aiResponse){
        try{
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(aiResponse);
            JsonNode textNode = rootNode.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text");

            String jsonContent = textNode.asText()
                    .replaceAll("```json\\n", "")
                    .replaceAll("\\n```", "")
                    .trim();


            JsonNode analysisJson = mapper.readTree(jsonContent);
            JsonNode analysisNode = analysisJson.path("analysis");
            StringBuilder fullAnalysis = new StringBuilder();
            addAnalysisSection(fullAnalysis, analysisNode, "overall", "Overall:");
            addAnalysisSection(fullAnalysis, analysisNode, "pace", "Pace:");
            addAnalysisSection(fullAnalysis, analysisNode, "heartRate", "Hear Rate:");
            addAnalysisSection(fullAnalysis, analysisNode, "caloriesBurned", "Calories:");


            List<String> improvements = extractImprovements(analysisJson.path("improvements"));
            List<String> suggestions = extractSuggestions(analysisJson.path("suggestions"));
            List<String> safety = extractSafetyGuideliness(analysisJson.path("safety"));

            return Recommendation.builder()
                    .activityId(activity.getId())
                    .userId(activity.getUserId())
                    .activityType(activity.getActivityType())
                    .recommendation(fullAnalysis.toString().trim())
                    .improvements(improvements)
                    .suggestions(suggestions)
                    .safety(safety)
                    .createdAt(LocalDateTime.now())
                    .build();

        } catch (Exception e){
            e.printStackTrace();
            return  createDefaultRecommendation(activity);
        }
    }

    private Recommendation createDefaultRecommendation(Activity activity) {
        return Recommendation.builder()
                .activityId(activity.getId())
                .userId(activity.getUserId())
                .activityType(activity.getActivityType())
                .recommendation("Unable to generate detailed analysis.")
                .improvements(Collections.singletonList("Continue with your current routine"))
                .suggestions(Collections.singletonList("Consider consulting a fitness professional"))
                .safety(Arrays.asList(
                        "Always warmup before exercise",
                        "Stay hydrated",
                        "Listen to your body"
                ))
                .createdAt(LocalDateTime.now())
                .build();
    }

    private List<String> extractSafetyGuideliness(JsonNode safetyNode) {
        List<String> safety = new ArrayList<>();
        if(safetyNode.isArray()){
            safetyNode.forEach(item -> safety.add(item.asText()) );
        }
        return safety.isEmpty() ? Collections.singletonList("Follow General safety guidliness.") :
                safety;
    }

    private List<String> extractSuggestions(JsonNode suggestionsNode) {
        List<String> suggestions = new ArrayList<>();
        if(suggestionsNode.isArray()){
            suggestionsNode.forEach(suggestion -> {
                String area = suggestion.path("workout").asText();
                String detail = suggestion.path("description").asText();
                suggestions.add(String.format("%s: %s", area, detail));
            });
        }
        return suggestions.isEmpty() ? Collections.singletonList("No Specific suggestions provided.") :
                suggestions;
    }

    private List<String> extractImprovements(JsonNode improvementsNode) {
        List<String> improvements = new ArrayList<>();
        if(improvementsNode.isArray()){
            improvementsNode.forEach(improvement -> {
                String area = improvement.path("area").asText();
                String detail = improvement.path("recommendation").asText();
                improvements.add(String.format("%s: %s", area, detail));
            });
        }
        return improvements.isEmpty() ? Collections.singletonList("No Specific improvements provided.") :
                improvements;
    }

    private void addAnalysisSection(StringBuilder fullAnalysis, JsonNode analysisNode, String key, String prefix) {

        if(!analysisNode.path(key).isMissingNode()){
            fullAnalysis.append(prefix)
                    .append(analysisNode.path(key).asText())
                    .append("\n\n");

        }
    }

    private String createPromptForActivity(Activity activity) {
        return String.format(
                "Analyze this fitness activity and provide detailed recommendations in the exact JSON format specified below. Do not include any markdown formatting (like ```json) in your response, just return the raw JSON.\n" +
                        "\n" +
                        "{\n" +
                        "  \"analysis\": {\n" +
                        "    \"overall\": \"Overall analysis here\",\n" +
                        "    \"pace\": \"Pace analysis here\",\n" +
                        "    \"heartRate\": \"Heart rate analysis here\",\n" +
                        "    \"caloriesBurned\": \"Calories analysis here\"\n" +
                        "  },\n" +
                        "  \"improvements\": [\n" +
                        "    {\n" +
                        "      \"area\": \"Area name\",\n" +
                        "      \"recommendation\": \"Detailed recommendation\"\n" +
                        "    }\n" +
                        "  ],\n" +
                        "  \"suggestions\": [\n" +
                        "    {\n" +
                        "      \"workout\": \"Workout name\",\n" +
                        "      \"description\": \"Detailed workout description\"\n" +
                        "    }\n" +
                        "  ],\n" +
                        "  \"safety\": [\n" +
                        "    \"Safety point 1\",\n" +
                        "    \"Safety point 2\"\n" +
                        "  ]\n" +
                        "}\n" +
                        "\n" +
                        "Activity Details:\n" +
                        "- Workout Type: %s\n" +
                        "- Duration: %d minutes\n" +
                        "- Calories Burned: %d kcal\n" +
                        "- Additional Metrics: %s\n",
                activity.getActivityType(),
                activity.getDuration(),
                activity.getCaloriesBurnied(), // Fixed the typo here from getCaloriesBurnied()
                activity.getAdditionalMetrics() != null ? activity.getAdditionalMetrics() : "None"
        );
    }

}

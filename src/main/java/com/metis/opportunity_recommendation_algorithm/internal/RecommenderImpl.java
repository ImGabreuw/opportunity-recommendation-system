package com.metis.opportunity_recommendation_algorithm.internal;

import com.metis.opportunity_recommendation_algorithm.api.Recommender;
import com.metis.opportunity_recommendation_algorithm.api.exception.RecommendationException;
import com.metis.opportunity_recommendation_algorithm.api.response.OpportunityResponse;
import com.metis.opportunity_recommendation_algorithm.internal.engine.RecommendationAlgorithm;
import com.metis.opportunity_recommendation_algorithm.internal.models.response.ScoredOpportunityResponse;
import com.metis.opportunity_recommendation_algorithm.internal.models.response.ScoredStudentResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
public class RecommenderImpl implements Recommender {

    private final RecommendationAlgorithm recommendationAlgorithm;

    @Override
    public List<OpportunityResponse> recommend(String studentId, int topN) throws RecommendationException {
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new RecommendationException("Student ID cannot be null or empty");
        }

        if (topN < 0) {
            throw new RecommendationException("TopN cannot be negative");
        }

        try {
            List<ScoredOpportunityResponse> scoredOpportunities = recommendationAlgorithm.recommend(studentId, topN);

            return scoredOpportunities
                    .stream()
                    .map(OpportunityMapper::mapToOpportunity)
                    .collect(Collectors.toList());

        } catch (IllegalArgumentException e) {
            log.warn("Student not found: {}", studentId);
            throw new RecommendationException("Student not found: " + studentId, e);
        } catch (Exception e) {
            log.error("Error recommending opportunities for student {}", studentId, e);
            throw new RecommendationException("Failed to recommend opportunities", e);
        }
    }

    /**
     * Monta um mapeamento global de oportunidades e candidatos
     *
     */
    @Override
    public Map<String, Set<ScoredStudentResponse>> globalRecomendation() {
        return recommendationAlgorithm.globalRecommendation();
    }

    /**
     * Retorna a topN lista de candidatos para uma oportunidade
     * @param opportunityId
     * @param topN
     *
     * @throws RecommendationException Se topN vier negativo ou se não receber opportunityID
     */
    @Override
    public List<ScoredStudentResponse> listCandidates(String opportunityId, int topN) {
        if(topN < 0) {
            throw new RecommendationException("TopN cannot be negative");
        }

        if(opportunityId == null || opportunityId.trim().isEmpty()) {
            throw new RecommendationException("Opportunity ID cannot be null or empty");
        }

        Map<String,Set<ScoredStudentResponse>> globalRecomendation = globalRecomendation();

        List<ScoredStudentResponse> candidates = globalRecomendation.get(opportunityId)
                .stream()
                .sorted(Comparator.comparingDouble(ScoredStudentResponse::score).reversed())
                .toList();

        return candidates.subList(0, Math.min(candidates.size(), topN));

    }

    /**
     * Retorna a topN oportunidades ou mais ou menos recomendadas globalmente
     * @param topN
     * @param isTopBest
     *
     * @throws RecommendationException Se topN vier negativo
     */
    @Override
    public List<OpportunityResponse> listTopOpportunities(int topN, boolean isTopBest) {
        if(topN < 0){
            throw new RecommendationException("Top N cannot be negative");
        }

        Map<String,Set<ScoredStudentResponse>> globalRecomendation = globalRecomendation();
        Map<String,Double> mapGlobalScores = new HashMap<>(globalRecomendation.size());

        for(Map.Entry<String, Set<ScoredStudentResponse>> entry : globalRecomendation.entrySet()){
            Double avgScore = entry.getValue().stream()
                    .mapToDouble(ScoredStudentResponse::score)
                    .average()
                    .orElse(0.0);

            mapGlobalScores.put(entry.getKey(), avgScore);

        }

        List<OpportunityResponse> opportunityResponses =  mapGlobalScores.keySet()
                    .stream()
                    .sorted(Comparator.comparing(mapGlobalScores::get).reversed())
                    .map(id -> new OpportunityResponse(id,null,mapGlobalScores.get(id)))
                    .toList();

        if(isTopBest){ //Retorna as topN melhores
            return opportunityResponses.subList(0,Math.min(opportunityResponses.size(), topN));
        }
        else{ //Retorna as topN piores
            int opportunitySize = opportunityResponses.size();
            if(topN > opportunitySize){
                return opportunityResponses;
            }
            else{
                return opportunityResponses.subList(opportunitySize-topN,opportunitySize);
            }
        }

    }

}
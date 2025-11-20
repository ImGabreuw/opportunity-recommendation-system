package com.metis.opportunity_recommendation_algorithm.api;

import com.metis.opportunity_recommendation_algorithm.api.response.OpportunityResponse;
import com.metis.opportunity_recommendation_algorithm.internal.models.response.ScoredOpportunityResponse;
import com.metis.opportunity_recommendation_algorithm.internal.models.response.ScoredStudentResponse;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface Recommender {

    List<OpportunityResponse> recommend(String studentId, int topN);

    Map<String, Set<ScoredStudentResponse>> globalRecomendation();

    List<ScoredStudentResponse> listCandidates(String opportunityId, int topN);

    List<OpportunityResponse> listTopOpportunities(int topN, boolean isTopBest);
}
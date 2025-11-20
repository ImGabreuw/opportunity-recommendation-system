package com.metis.opportunity_recommendation_algorithm.internal.models.response;

import com.metis.opportunity_recommendation_algorithm.internal.models.Node;

public record ScoredStudentResponse(Node student, double score) {
}

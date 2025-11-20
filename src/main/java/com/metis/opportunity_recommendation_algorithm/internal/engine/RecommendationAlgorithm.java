package com.metis.opportunity_recommendation_algorithm.internal.engine;

import java.util.*;
import java.util.stream.Collectors;

import com.metis.opportunity_recommendation_algorithm.internal.models.KnowledgeGraph;
import com.metis.opportunity_recommendation_algorithm.internal.models.Node;
import com.metis.opportunity_recommendation_algorithm.internal.models.enums.RelationType;
import com.metis.opportunity_recommendation_algorithm.internal.models.response.ScoredOpportunityResponse;

import com.metis.opportunity_recommendation_algorithm.internal.models.response.ScoredStudentResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RecommendationAlgorithm {

    private final KnowledgeGraph graph;

    /**
        Devolve a lista de oportunidades recomendadas ao aluno, de forma rankeada.

        @param studentId Id do aluno
        @param topN Número de recomendações
     */
    public List<ScoredOpportunityResponse> recommend(String studentId, int topN) {
        Node student = graph.getNode(studentId);

        if (student == null) {
            throw new IllegalArgumentException("Student not found");
        }

        //Obtem as habilidades do aluno
        Set<Node> studentSkills = graph.getNodesConnectedFrom(student, RelationType.HAS_SKILL);
        //Obtem os temas de interesse do aluno
        Set<Node> studentThemes = graph.getNodesConnectedFrom(student, RelationType.INTERESTED_IN);

        //Para cada tema e habilidade, adiciona na lista as oportunidades relacionadas (ainda sem rankear)
        Set<Node> candidateOpportunities = new HashSet<>();
        for (Node habilidade : studentSkills) {
            candidateOpportunities.addAll(graph.getNodesConnectedTo(habilidade, RelationType.REQUIRES_SKILL));
        }
        for (Node tema : studentThemes) {
            candidateOpportunities.addAll(graph.getNodesConnectedTo(tema, RelationType.RELATED_TO_THEME));
        }

        //Realiza o rankeamento
        List<ScoredOpportunityResponse> scoredOpportunities = new ArrayList<>();
        for (Node oportunidade : candidateOpportunities) {
            double score = 0.0;

            //Verifica se as habilidades de cada oportunidade batem com as do aluno
            //Para cada match, aumenta a pontuação da oportunidade em 2.0
            Set<Node> opportunitySkills = graph.getNodesConnectedFrom(oportunidade, RelationType.REQUIRES_SKILL);
            for (Node requiredSkill : opportunitySkills) {
                if (studentSkills.contains(requiredSkill)) {
                    score += RelationType.REQUIRES_SKILL.getWeight();
                }
            }

            //Repete o processo acima com os temas, aumentando a pontuação em 1.5
            Set<Node> opportunityThemes = graph.getNodesConnectedFrom(oportunidade, RelationType.RELATED_TO_THEME);
            for (Node relatedTheme : opportunityThemes) {
                if (studentThemes.contains(relatedTheme)) {
                    score += RelationType.RELATED_TO_THEME.getWeight();
                }
            }

            if (score > 0) {
                scoredOpportunities.add(new ScoredOpportunityResponse(oportunidade, score));
            }
        }

        //Retorna a lista na ordem decrescente de pontuação
        return scoredOpportunities.stream()
                .sorted(Comparator.comparingDouble(ScoredOpportunityResponse::score).reversed())
                .limit(topN)
                .collect(Collectors.toList());
    }

    /**
        Monta um mapeamento global de recomendações, permitindo avaliar o aluno
        mais adequado para uma oportunidade e a oportunidade  de pior score global
     */
    public Map<String, Set<ScoredStudentResponse>> globalRecommendation() {
        Map<String, Set<ScoredStudentResponse>> globalRecommendation = new HashMap<>();
        Set<Node> opportunites = graph.getOpportunities();

        if(opportunites.isEmpty()){
            throw new IllegalArgumentException("Opportunities not found");
        }

        opportunites.forEach(op -> globalRecommendation.putIfAbsent(op.getId(), new HashSet<>()));

        Set<Node> students = graph.getStudents();
        if(students.isEmpty()){
            throw new IllegalArgumentException("Students not found");
        }
        for(Node student : students){
            List<ScoredOpportunityResponse> recommendedOpportunities = recommend(student.getId(), opportunites.size());

            for(ScoredOpportunityResponse scoredOpportunityResponse : recommendedOpportunities){
                Node opportunity = scoredOpportunityResponse.opportunity();

                Set<ScoredStudentResponse> studentResponses = globalRecommendation.get(opportunity.getId());

                studentResponses.add(new  ScoredStudentResponse(student, scoredOpportunityResponse.score()));

                studentResponses = studentResponses.stream()
                       .sorted(Comparator.comparingDouble(ScoredStudentResponse::score).reversed())
                       .collect(Collectors.toSet());
            }
        }

        return globalRecommendation;

    }

}
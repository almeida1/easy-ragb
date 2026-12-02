package com.fatec.easy.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import com.fatec.easy.model.EvaluationResult;
import com.fatec.easy.model.RagAnswerResponse;

class DefaultRagTriadServiceTest {

    @Test
    void answerUsesTheAssistantAndReturnsAnEasyRagResponse() {
        IRagAssistante assistant = message -> "Resposta baseada no contexto recuperado";
        IEvaluationPort evaluationPort = (question, answer, context) -> new EvaluationResult(
                true,
                "Resposta alinhada ao contexto",
                0.95,
                "contexto recuperado"
        );

        // Adapta a interface do assistente para as portas de Retrieval e Generation
        var adapter = new LangChainRagAdapter(assistant, null);

        // Passa as três portas exigidas pelo novo construtor
        DefaultRagTriadService service = new DefaultRagTriadService(
                evaluationPort,
                adapter,  // IRetrievalPort
                adapter   // IAnswerGenerationPort
        );

        RagAnswerResponse response = service.answer("Explique o conceito de RAG");

        assertEquals("Resposta baseada no contexto recuperado", response.answer());
        assertNotNull(response.context());
        assertFalse(response.context().isEmpty());
        assertEquals(true, response.evaluation().isAccurate());
    }

    @Test
    void shouldReturnOfflineFallbackGracefullyWhenOllamaThrowsConnectionException() {
        IRagAssistante failingAssistant = message -> {
            throw new RuntimeException(new java.net.ConnectException("Connection refused: connect"));
        };
        IEvaluationPort evaluationPort = (question, answer, context) -> new EvaluationResult(
                false, "Não deve ser chamado", 0.0, "Não deve ser chamado"
        );

        var adapter = new LangChainRagAdapter(failingAssistant, null);
        DefaultRagTriadService service = new DefaultRagTriadService(
                evaluationPort,
                adapter,
                adapter
        );

        RagAnswerResponse response = service.answer("Pergunta qualquer");

        assertEquals(LangChainRagAdapter.OLLAMA_OFFLINE_MESSAGE, response.answer());
        assertEquals(false, response.evaluation().isAccurate());
        assertEquals(0.0, response.evaluation().score());
        assertNotNull(response.evaluation().rationale());
    }
}
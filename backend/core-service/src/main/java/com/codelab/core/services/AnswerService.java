package com.codelab.core.services;

import com.codelab.core.dto.*;
import com.codelab.core.entities.*;
import com.codelab.core.kafka.AnswerEventProducer;
import com.codelab.core.repositories.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnswerService {
    private final AnswerRepository answerRepository;
    private final QuestionService questionService;
    private final UserRepository userRepository;
    private final AnswerEventProducer answerEventProducer;

    public AnswerService(AnswerRepository answerRepository,
                         QuestionService questionService,
                         UserRepository userRepository,
                         AnswerEventProducer answerEventProducer) {
        this.answerRepository = answerRepository;
        this.questionService = questionService;
        this.userRepository = userRepository;
        this.answerEventProducer = answerEventProducer;
    }

    /**
     * Cria uma resposta com status PENDING e publica no Kafka (answers.imported).
     * O verification-service consome, verifica e publica em answers.verified.
     * O AnswerVerifiedConsumer do core atualiza o status no DB.
     * Retorna 202 Accepted com a resposta em estado PENDING.
     */
    public Answer createAnswer(AnswerCreateRequest request, java.security.Principal principal) {
        Answer answer = new Answer();
        answer.setAnswerBody(request.answerBody());

        Question question = questionService.getQuestionById(request.questionId());
        answer.setQuestion(question);
        answer.setVerificationStatus(VerificationStatus.PENDING);

        if (principal != null) {
            userRepository.findByEmail(principal.getName()).ifPresent(answer::setUser);
        }

        Answer savedAnswer = answerRepository.save(answer);

        // Publica evento assíncrono para o verification-service
        answerEventProducer.publishAnswerImported(savedAnswer);

        return savedAnswer;
    }

    public Answer updateAnswer(long id, AnswerCreateRequest request, java.security.Principal principal) {
        Answer answer = answerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Answer not found with id: " + id));

        answer.setAnswerBody(request.answerBody());
        Question question = questionService.getQuestionById(request.questionId());
        answer.setQuestion(question);
        answer.setVerificationStatus(VerificationStatus.PENDING);

        if (principal != null) {
            userRepository.findByEmail(principal.getName()).ifPresent(answer::setUser);
        }

        Answer updatedAnswer = answerRepository.save(answer);

        // Re-publica para reverificação assíncrona
        answerEventProducer.publishAnswerImported(updatedAnswer);

        return updatedAnswer;
    }

    public void deleteAnswer(long id) {
        if (!answerRepository.existsById(id)) {
            throw new RuntimeException("Answer not found with id: " + id);
        }
        answerRepository.deleteById(id);
    }

    public Answer getAnswerById(long id) {
        return answerRepository.findWithDetailsById(id)
                .orElseThrow(() -> new RuntimeException("Answer not found with id: " + id));
    }

    public List<Answer> getAllAnswers() {
        return answerRepository.findAll();
    }

    public List<Answer> getUserAnswersById(long id) {
        return answerRepository.findByUserId(id);
    }
}

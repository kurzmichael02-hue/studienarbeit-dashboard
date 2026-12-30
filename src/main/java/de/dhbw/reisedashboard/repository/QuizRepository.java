package de.dhbw.reisedashboard.repository;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.model.Quiz;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, Integer> {

    // nur die eigene Runde; Lektion und Sprache kommen mit, weil open-in-view aus ist
    @EntityGraph(attributePaths = {"lektion", "lektion.sprache"})
    Optional<Quiz> findByQuizIDAndBenutzer(Integer quizID, Benutzer benutzer);
}

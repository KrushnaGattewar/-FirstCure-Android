package com.firstcure.app.symptoms

class SymptomInterviewEngine {

    private var currentQuestionId: String? = SymptomTree.START_ID
    private val collected = SymptomAnswers()

    /** Returns the current question to show, or null if the interview is complete. */
    fun currentQuestion(): QuestionNode? {
        return currentQuestionId?.let { SymptomTree.tree[it] }
    }

    /**
     * Records the user's answer and advances to the next question based on
     * the branching logic defined in the tree.
     */
    fun answer(optionValue: String) {
        val question = currentQuestion() ?: return
        val selectedOption = question.options.find { it.value == optionValue } ?: return

        collected.answers[question.id] = optionValue
        currentQuestionId = selectedOption.nextQuestionId
    }

    fun isComplete(): Boolean = currentQuestionId == null

    fun getResults(): SymptomAnswers = collected

    /** Progress indicator for UI, e.g. "Question 4 of ~11" */
    fun questionsAnsweredCount(): Int = collected.answers.size
}

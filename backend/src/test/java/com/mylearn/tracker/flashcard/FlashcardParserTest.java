package com.mylearn.tracker.flashcard;

import com.mylearn.tracker.flashcard.FlashcardParser.Card;
import com.mylearn.tracker.note.NoteFormat;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FlashcardParserTest {

    @Test
    void markdownCardsWithMultiLineAnswersAndCode() {
        String md = """
                # Spring

                Some intro text. A: not a card, no question before it.

                Q: What does DI stand for?
                A: Dependency injection.
                It continues here.

                - **Q:** Show a bean
                - **A:** Like this:
                ```java
                @Bean

                Foo foo() { return new Foo(); }
                ```

                Q: question without answer

                ## Next
                q: lower case works
                a: yes
                """;
        List<Card> cards = FlashcardParser.parse(md, NoteFormat.MARKDOWN);
        assertThat(cards).extracting(Card::question)
                .containsExactly("What does DI stand for?", "Show a bean", "lower case works");
        assertThat(cards.get(0).answer()).isEqualTo("Dependency injection.\nIt continues here.");
        assertThat(cards.get(1).answer()).contains("```java").contains("Foo foo()").endsWith("```");
    }

    @Test
    void htmlNotesUseTheirParagraphs() {
        String html = "<h2>Cards</h2><p>Q: Capital of France?</p><p>A: Paris</p><p>other text</p>";
        List<Card> cards = FlashcardParser.parse(html, NoteFormat.HTML);
        assertThat(cards).containsExactly(new Card(FlashcardParser.key("Capital of France?"), "Capital of France?", "Paris"));
    }

    @Test
    void sameQuestionTwiceIsOneCard_keyIgnoresCaseAndSpacing() {
        List<Card> cards = FlashcardParser.parse("Q: What  is X?\nA: one\n\nQ: what is x?\nA: two\n", NoteFormat.MARKDOWN);
        assertThat(cards).hasSize(1);
        assertThat(FlashcardParser.key("What  is X?")).isEqualTo(FlashcardParser.key("what is x?"));
    }

    @Test
    void numberedMarkersQ1A1AreCardsToo() {
        String md = """
                Q1: First?
                A1: One

                - **Q2:** Second?
                - **A2:** Two

                Q10. not a marker

                Q3: Third?
                A3: Three
                """;
        List<Card> cards = FlashcardParser.parse(md, NoteFormat.MARKDOWN);
        assertThat(cards).extracting(Card::question).containsExactly("First?", "Second?", "Third?");
        assertThat(cards).extracting(Card::answer).containsExactly("One", "Two", "Three");
        // the same card written as Q:/A: has the same identity, so schedules carry over
        assertThat(FlashcardParser.parse("Q: First?\nA: One\n", NoteFormat.MARKDOWN).get(0).key()).isEqualTo(cards.get(0).key());
    }
}

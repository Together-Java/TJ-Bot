package org.togetherjava.tjbot.features.utils;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class LinkDetectionTest {

    private static List<Arguments> provideMarkLinksTests() {
        return List.of(
                Arguments.of("basic markdown link", List.of("http://dead/x"),
                        "[Guide](http://dead/x)", "[Guide](http://dead/x) (link broken)"),
                Arguments.of("live link", List.of(), "[Guide](http://alive/x)",
                        "[Guide](http://alive/x)"),
                Arguments.of("url mid-sentence", List.of("http://dead/x"), "see http://dead/x now",
                        "see http://dead/x (link broken) now"),
                Arguments.of("no links", List.of(), "Hi Kosta", "Hi Kosta"),
                Arguments.of("same dead url twice", List.of("http://dead/x"),
                        "a http://dead/x b http://dead/x c",
                        "a http://dead/x (link broken) b http://dead/x (link broken) c"),
                Arguments.of("one dead url is a prefix of another",
                        List.of("http://dead", "http://dead/x"), "http://dead/x",
                        "http://dead/x (link broken)"),
                Arguments.of("list order differs from text order", List.of("http://b", "http://a"),
                        "x http://a y http://b",
                        "x http://a (link broken) y http://b (link broken)"),
                Arguments.of("markdown and ordinary in one text",
                        List.of("http://dead/x", "http://dead/y"),
                        "[Guide](http://dead/x) and http://dead/y",
                        "[Guide](http://dead/x) (link broken) and http://dead/y (link broken)"),
                Arguments.of("ordinary url inside prose parentheses", List.of("http://dead/x"),
                        "(see http://dead/x)", "(see http://dead/x (link broken))"),
                Arguments.of("truncated markdown lin kno closing parentheses",
                        List.of("http://dead/x"), "[Guide](http://dead/x",
                        "[Guide](http://dead/x (link broken)"),
                Arguments.of("live and dead", List.of("http://dead/x"),
                        "[A](http://alive/x) [B](http://dead/x)",
                        "[A](http://alive/x) [B](http://dead/x) (link broken)"));
    }

    @ParameterizedTest
    @MethodSource("provideMarkLinksTests")
    void markLinks(String testName, List<String> deadLinks, String text, String expected) {
        assertEquals(expected, LinkDetection.markLinks(deadLinks, text, "(link broken)"), testName);
    }
}

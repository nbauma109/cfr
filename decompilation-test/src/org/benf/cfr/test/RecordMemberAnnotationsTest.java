package org.benf.cfr.test;

import org.benf.cfr.reader.api.CfrDriver;
import org.benf.cfr.reader.api.OutputSinkFactory;
import org.benf.cfr.reader.util.getopt.OptionsImpl;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RecordMemberAnnotationsTest {
    @Test
    void preservesConstructorParameterAndAccessorAnnotations() {
        Path classFile = Paths.get("decompilation-test", "test-fixtures", "records",
                "AnnotatedRecordFixture.class");
        String output = decompile(classFile);
        assertTrue(Pattern.compile("@(?:[\\w$.]+\\.)?ConstructorMarker\\s+AnnotatedRecordFixture\\s*\\(")
                .matcher(output).find(), output);
        assertTrue(Pattern.compile("AnnotatedRecordFixture\\s*\\(\\s*@(\\w+\\.)?ParameterMarker\\s+int\\s+value\\s*\\)")
                .matcher(output).find(), output);
        assertTrue(Pattern.compile("@(?:[\\w$.]+\\.)?TypeMarker\\s+int\\s+value\\s*\\(")
                .matcher(output).find(), output);
    }

    @Test
    void hidesUnannotatedImplicitConstructorAndAccessors() {
        Path classFile = Paths.get("decompilation-test", "test-data", "precompiled_tests",
                "java_16", "org", "benf", "cfr", "tests", "RecordTest1.class");
        String output = decompile(classFile);
        assertTrue(Pattern.compile("record\\s+RecordTest1\\s*\\(\\s*(?:java\\.lang\\.)?String\\s+firstName,\\s*(?:java\\.lang\\.)?String\\s+lastName\\s*\\)")
                .matcher(output).find(), output);
        assertTrue(!Pattern.compile("\\b(?:String|java\\.lang\\.String)\\s+(?:firstName|lastName)\\s*\\(")
                .matcher(output).find(), output);
        assertTrue(!Pattern.compile("(?m)^\\s*(?:public\\s+)?RecordTest1\\s*\\(")
                .matcher(output).find(), output);
    }

    @Test
    void retainsExplicitConstructorWhenAssignmentsAreNotImplicit() {
        Path classFile = Paths.get("decompilation-test", "test-data", "precompiled_tests",
                "java_16", "org", "benf", "cfr", "tests", "RecordTest6.class");
        String output = decompile(classFile);
        assertTrue(Pattern.compile("\\bRecordTest6\\s*\\(\\s*(?:java\\.lang\\.)?String\\s+firstName,\\s*(?:java\\.lang\\.)?String\\s+lastName,\\s*RecordTest2\\s+child\\s*\\)\\s*\\{")
                .matcher(output).find(), output);
        assertTrue(output.contains("this.firstName = \"fred\""), output);
        assertTrue(output.contains("this.child = null"), output);
    }

    private static String decompile(Path classFile) {
        assertTrue(Files.isRegularFile(classFile), "Missing compiled record fixture: " + classFile);

        StringBuilder source = new StringBuilder();
        OutputSinkFactory sinks = new OutputSinkFactory() {
            @Override
            public List<SinkClass> getSupportedSinks(SinkType type, Collection<SinkClass> available) {
                return Collections.singletonList(SinkClass.STRING);
            }

            @Override
            public <T> Sink<T> getSink(final SinkType type, SinkClass sinkClass) {
                return value -> {
                    if (type == SinkType.JAVA) {
                        source.append(value);
                    }
                };
            }
        };
        CfrDriver driver = new CfrDriver.Builder()
                .withOptions(Collections.singletonMap(OptionsImpl.SHOW_CFR_VERSION.getName(), "false"))
                .withOutputSink(sinks)
                .build();
        driver.analyse(Collections.singletonList(classFile.toAbsolutePath().toString()));

        return source.toString();
    }
}

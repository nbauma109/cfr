package org.benf.cfr.test;

import org.benf.cfr.reader.api.CfrDriver;
import org.benf.cfr.reader.api.OutputSinkFactory;
import org.benf.cfr.reader.entities.ClassFile;
import org.benf.cfr.reader.entities.ClassFileField;
import org.benf.cfr.reader.state.ClassFileSourceImpl;
import org.benf.cfr.reader.state.DCCommonState;
import org.benf.cfr.reader.util.bytestream.BaseByteData;
import org.benf.cfr.reader.util.output.ToStringDumper;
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
import static org.junit.jupiter.api.Assertions.assertEquals;

class RecordVarargsTest {
    @Test
    void emitsVarargsForRecordWithVarargsCanonicalConstructor() {
        String source = decompile("RecordVarargsFixture");
        assertTrue(Pattern.compile("record\\s+RecordVarargsFixture\\s*\\(\\s*(?:java\\.lang\\.)?String\\s*\\.\\.\\.\\s*values")
                .matcher(source).find(), source);
    }

    @Test
    void preservesArraySyntaxForRecordWithoutVarargsConstructor() {
        String source = decompile("RecordArrayFixture");
        assertTrue(Pattern.compile("record\\s+RecordArrayFixture\\s*\\(\\s*(?:java\\.lang\\.)?String\\[\\]\\s+values")
                .matcher(source).find(), source);
    }

    @Test
    void emitsVarargsForGenericRecord() {
        String source = decompile("RecordSignatureVarargsFixture");
        assertTrue(Pattern.compile("record\\s+RecordSignatureVarargsFixture\\s*<T>\\s*\\(\\s*T\\s*\\.\\.\\.\\s*values")
                .matcher(source).find(), source);
    }

    @Test
    void preservesMultipleComponentsWithAnOverloadedConstructor() {
        Path classFile = Paths.get("decompilation-test", "test-data", "precompiled_tests",
                "java_16", "org", "benf", "cfr", "tests", "RecordTest2.class");
        String source = decompile(classFile);
        assertTrue(Pattern.compile("record\\s+RecordTest2\\s*\\(\\s*(?:java\\.lang\\.)?String\\s+firstName,\\s*(?:java\\.lang\\.)?String\\s+lastName,\\s*RecordTest2\\s+child\\s*\\)")
                .matcher(source).find(), source);
        assertTrue(!source.contains("..."), source);
        assertTrue(Pattern.compile("RecordTest2\\s*\\(\\s*(?:java\\.lang\\.)?String\\s+one\\s*\\)")
                .matcher(source).find(), source);
    }

    @Test
    void ignoresVarargsFormattingForScalarFields() throws Exception {
        Path classFile = Paths.get("decompilation-test", "test-data", "precompiled_tests",
                "java_16", "org", "benf", "cfr", "tests", "RecordTest1.class");
        OptionsImpl options = new OptionsImpl(Collections.<String, String>emptyMap());
        ClassFile owner = new ClassFile(new BaseByteData(Files.readAllBytes(classFile)),
                classFile.toString(), new DCCommonState(options, new ClassFileSourceImpl(options)));
        ClassFileField firstName = owner.getFields().stream()
                .filter(field -> "firstName".equals(field.getFieldName())).findFirst().get();

        // Invalid varargs metadata must not turn a scalar component into an array type.
        ToStringDumper normal = new ToStringDumper();
        firstName.dumpAsRecord(normal, owner, false);
        ToStringDumper requestedVarargs = new ToStringDumper();
        firstName.dumpAsRecord(requestedVarargs, owner, true);
        assertEquals(normal.toString(), requestedVarargs.toString());
        assertTrue(requestedVarargs.toString().endsWith("String firstName"), requestedVarargs.toString());
    }

    private static String decompile(String simpleClassName) {
        Path classFile = Paths.get("decompilation-test", "fixtures", "record-varargs",
                simpleClassName + ".class");
        return decompile(classFile);
    }

    private static String decompile(Path classFile) {
        assertTrue(Files.exists(classFile), "Missing record fixture: " + classFile);

        StringBuilder output = new StringBuilder();
        OutputSinkFactory sinkFactory = new OutputSinkFactory() {
            @Override
            public List<SinkClass> getSupportedSinks(SinkType sinkType, Collection<SinkClass> available) {
                return Collections.singletonList(SinkClass.STRING);
            }

            @Override
            public <T> Sink<T> getSink(SinkType sinkType, SinkClass sinkClass) {
                return value -> {
                    if (sinkType == SinkType.JAVA) {
                        output.append(value);
                    }
                };
            }
        };
        CfrDriver driver = new CfrDriver.Builder()
                .withOptions(Collections.singletonMap(OptionsImpl.SHOW_CFR_VERSION.getName(), "false"))
                .withOutputSink(sinkFactory)
                .build();
        driver.analyse(Collections.singletonList(classFile.toAbsolutePath().toString()));
        return output.toString();
    }
}

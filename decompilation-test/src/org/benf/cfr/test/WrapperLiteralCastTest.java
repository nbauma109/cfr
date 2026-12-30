package org.benf.cfr.test;

import org.benf.cfr.reader.api.CfrDriver;
import org.benf.cfr.reader.bytecode.analysis.loc.BytecodeLoc;
import org.benf.cfr.reader.bytecode.analysis.parse.expression.CastExpression;
import org.benf.cfr.reader.bytecode.analysis.parse.expression.Literal;
import org.benf.cfr.reader.bytecode.analysis.parse.literal.TypedLiteral;
import org.benf.cfr.reader.bytecode.analysis.types.JavaRefTypeInstance;
import org.benf.cfr.reader.bytecode.analysis.types.discovery.InferredJavaType;
import org.benf.cfr.reader.util.output.ToStringDumper;
import org.benf.cfr.reader.api.OutputSinkFactory;
import org.benf.cfr.reader.util.getopt.OptionsImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WrapperLiteralCastTest {
    @Test
    void narrowsOnlyIntegerLiteralsForNarrowBoxedTypes() {
        assertCast("Byte", "(byte)65");
        assertCast("Short", "(short)65");
        assertCast("Character", "(char)65");
        assertCast("Integer", "65");
    }

    @Test
    void doesNotAddNarrowingToNonIntegerLiteralsOrExpressions() {
        JavaRefTypeInstance boxedLong = JavaRefTypeInstance.createTypeConstant("java.lang.Long");
        CastExpression longCast = new CastExpression(BytecodeLoc.NONE,
                new InferredJavaType(boxedLong, InferredJavaType.Source.TEST),
                new Literal(TypedLiteral.getLong(65)));
        assertEquals("(java.lang.Long)65L", ToStringDumper.toString(longCast));

        JavaRefTypeInstance object = JavaRefTypeInstance.createTypeConstant("java.lang.Object");
        CastExpression outerCast = new CastExpression(BytecodeLoc.NONE,
                new InferredJavaType(object, InferredJavaType.Source.TEST), longCast);
        String output = ToStringDumper.toString(outerCast);
        assertTrue(output.startsWith("(java.lang.Object)"), output);
        assertTrue(output.equals("(java.lang.Object)(java.lang.Long)65L") ||
                output.equals("(java.lang.Object)((java.lang.Long)65L)"), output);
    }

    private static void assertCast(String wrapper, String expectedSuffix) {
        JavaRefTypeInstance target = JavaRefTypeInstance.createTypeConstant("java.lang." + wrapper);
        CastExpression expression = new CastExpression(BytecodeLoc.NONE,
                new InferredJavaType(target, InferredJavaType.Source.TEST),
                new Literal(TypedLiteral.getInt(65)));
        String source = ToStringDumper.toString(expression);
        assertTrue(source.matches("\\((?:java\\.lang\\.)?" + wrapper + "\\)" +
                java.util.regex.Pattern.quote(expectedSuffix)), source);
    }

    @Test
    void recompilesNarrowedBoxedConstructorArguments(@TempDir Path temporaryDirectory) throws Exception {
        Path classFile = Paths.get("target", "test-classes", "org", "benf", "cfr", "test",
                "WrapperCastFixture.class");
        assertTrue(Files.isRegularFile(classFile), "Missing fixture: " + classFile);

        StringBuilder generatedJava = new StringBuilder();
        OutputSinkFactory sinks = new OutputSinkFactory() {
            @Override
            public List<SinkClass> getSupportedSinks(SinkType type, Collection<SinkClass> available) {
                return Collections.singletonList(SinkClass.STRING);
            }

            @Override
            public <T> Sink<T> getSink(final SinkType type, SinkClass sinkClass) {
                return value -> {
                    if (type == SinkType.JAVA) {
                        generatedJava.append(value);
                    }
                };
            }
        };

        CfrDriver driver = new CfrDriver.Builder()
                .withOptions(Collections.singletonMap(OptionsImpl.SHOW_CFR_VERSION.getName(), "false"))
                .withOutputSink(sinks)
                .build();
        driver.analyse(Collections.singletonList(classFile.toAbsolutePath().toString()));
        assertTrue(generatedJava.length() > 0, "No decompiled Java was produced");

        Path generatedFile = temporaryDirectory.resolve(Paths.get("org", "benf", "cfr",
                "test", "WrapperCastFixture.java"));
        Files.createDirectories(generatedFile.getParent());
        Files.write(generatedFile, generatedJava.toString().getBytes(StandardCharsets.UTF_8));

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "The regression test requires a Java compiler");
        Path compiledDirectory = temporaryDirectory.resolve("compiled");
        Files.createDirectories(compiledDirectory);
        ByteArrayOutputStream diagnostics = new ByteArrayOutputStream();
        int result = compiler.run(null, diagnostics, diagnostics, "-classpath",
                Paths.get("target", "test-classes").toAbsolutePath().toString(),
                "-d", compiledDirectory.toString(), generatedFile.toString());

        assertEquals(0, result, new String(diagnostics.toByteArray(), StandardCharsets.UTF_8));
        assertTrue(Files.isRegularFile(compiledDirectory.resolve(Paths.get("org", "benf",
                "cfr", "test", "WrapperCastFixture.class"))));
    }
}

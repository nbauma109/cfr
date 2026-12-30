package org.benf.cfr.test;

import org.benf.cfr.reader.bytecode.analysis.loc.BytecodeLoc;
import org.benf.cfr.reader.bytecode.analysis.parse.Expression;
import org.benf.cfr.reader.bytecode.analysis.parse.expression.AbstractConstructorInvokation;
import org.benf.cfr.reader.bytecode.analysis.parse.expression.ConstructorInvokationSimple;
import org.benf.cfr.reader.bytecode.analysis.parse.expression.Literal;
import org.benf.cfr.reader.bytecode.analysis.parse.expression.MemberFunctionInvokation;
import org.benf.cfr.reader.bytecode.analysis.parse.literal.TypedLiteral;
import org.benf.cfr.reader.bytecode.analysis.parse.lvalue.StaticVariable;
import org.benf.cfr.reader.bytecode.analysis.parse.utils.Pair;
import org.benf.cfr.reader.bytecode.analysis.types.JavaRefTypeInstance;
import org.benf.cfr.reader.bytecode.analysis.types.JavaTypeInstance;
import org.benf.cfr.reader.bytecode.analysis.types.MethodPrototype;
import org.benf.cfr.reader.bytecode.analysis.types.RawJavaType;
import org.benf.cfr.reader.bytecode.analysis.types.discovery.InferredJavaType;
import org.benf.cfr.reader.entities.ClassFileField;
import org.benf.cfr.reader.entities.Method;
import org.benf.cfr.reader.entities.classfilehelpers.ClassFileDumperEnum;
import org.benf.cfr.reader.entities.constantpool.ConstantPoolEntryMethodRef;
import org.benf.cfr.reader.util.bytestream.BaseByteData;
import org.benf.cfr.reader.util.output.Dumper;
import org.benf.cfr.reader.util.output.ToStringDumper;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EnumMissingFieldMetadataTest {
    @Test
    void emitsRecoveredEnumEntryWhenFieldMetadataIsUnavailable() throws Exception {
        JavaRefTypeInstance owner = JavaRefTypeInstance.createTypeConstant("sample.RecoveredEnum");
        JavaRefTypeInstance stringType = JavaRefTypeInstance.createTypeConstant("java.lang.String");
        MethodPrototype prototype = new MethodPrototype(null, null, owner, "<init>", true,
                Method.MethodConstructor.NOT, null, Arrays.<JavaTypeInstance>asList(stringType, RawJavaType.INT),
                RawJavaType.VOID, Collections.<JavaTypeInstance>emptyList(), false, null, false,
                "(Ljava/lang/String;I)V");
        ConstantPoolEntryMethodRef reference = new ConstantPoolEntryMethodRef(null,
                new BaseByteData(new byte[5]), false) {
            @Override
            public MethodPrototype getMethodPrototype() {
                return prototype;
            }

            @Override
            public boolean isInitMethod() {
                return true;
            }
        };
        InferredJavaType type = new InferredJavaType(owner, InferredJavaType.Source.TEST);
        List<Expression> args = Arrays.<Expression>asList(
                new Literal(TypedLiteral.getString("RECOVERED")), Literal.INT_ZERO);
        MemberFunctionInvokation invocation = new MemberFunctionInvokation(BytecodeLoc.NONE,
                null, reference, Literal.NULL, owner, true, args, Collections.<Boolean>emptyList());
        AbstractConstructorInvokation constructor = new ConstructorInvokationSimple(
                BytecodeLoc.NONE, invocation, type, type, args);
        StaticVariable entry = new StaticVariable(type, owner, "RECOVERED");

        // Test the fallback for a recovered enum initializer whose declaration metadata is missing.
        // The helper is private; invoke it directly without inventing a malformed corpus class.
        java.lang.reflect.Method dumpEntry = ClassFileDumperEnum.class.getDeclaredMethod(
                "dumpEntry", Dumper.class, Pair.class, boolean.class, JavaTypeInstance.class, List.class);
        dumpEntry.setAccessible(true);
        ToStringDumper output = new ToStringDumper();
        dumpEntry.invoke(null, output, Pair.make(entry, constructor), true, owner,
                Collections.<ClassFileField>emptyList());
        assertEquals("RECOVERED;\n", output.toString());
    }
}

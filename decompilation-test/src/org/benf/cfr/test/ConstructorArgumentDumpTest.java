package org.benf.cfr.test;

import org.benf.cfr.reader.bytecode.analysis.loc.BytecodeLoc;
import org.benf.cfr.reader.bytecode.analysis.parse.Expression;
import org.benf.cfr.reader.bytecode.analysis.parse.expression.ConstructorInvokationSimple;
import org.benf.cfr.reader.bytecode.analysis.parse.expression.Literal;
import org.benf.cfr.reader.bytecode.analysis.parse.expression.MemberFunctionInvokation;
import org.benf.cfr.reader.bytecode.analysis.parse.literal.TypedLiteral;
import org.benf.cfr.reader.bytecode.analysis.types.JavaArrayTypeInstance;
import org.benf.cfr.reader.bytecode.analysis.types.JavaRefTypeInstance;
import org.benf.cfr.reader.bytecode.analysis.types.JavaTypeInstance;
import org.benf.cfr.reader.bytecode.analysis.types.MethodPrototype;
import org.benf.cfr.reader.bytecode.analysis.types.RawJavaType;
import org.benf.cfr.reader.bytecode.analysis.types.discovery.InferredJavaType;
import org.benf.cfr.reader.entities.Method;
import org.benf.cfr.reader.entities.constantpool.ConstantPoolEntryMethodRef;
import org.benf.cfr.reader.util.bytestream.BaseByteData;
import org.benf.cfr.reader.util.output.ToStringDumper;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConstructorArgumentDumpTest {
    @Test
    void narrowsFixedArgumentsAndLeavesExpandedVarargsAlone() {
        JavaRefTypeInstance owner = JavaRefTypeInstance.createTypeConstant("sample.Target");
        List<JavaTypeInstance> parameters = Arrays.asList(RawJavaType.BYTE, RawJavaType.SHORT,
                RawJavaType.INT, new JavaArrayTypeInstance(1, RawJavaType.INT));
        MethodPrototype prototype = new MethodPrototype(null, null, owner, "<init>", true,
                Method.MethodConstructor.NOT, null, parameters, RawJavaType.VOID,
                Collections.<JavaTypeInstance>emptyList(), true, null, false, "(BSI[I)V");

        // Supply the already-resolved method reference, as the varargs rewriter does.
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
        List<Expression> arguments = Arrays.<Expression>asList(
                new Literal(TypedLiteral.getInt(7)), new Literal(TypedLiteral.getInt(300)),
                new Literal(TypedLiteral.getInt(4)), new Literal(TypedLiteral.getInt(5)),
                new Literal(TypedLiteral.getInt(6)));
        InferredJavaType type = new InferredJavaType(owner, InferredJavaType.Source.TEST);
        MemberFunctionInvokation invocation = new MemberFunctionInvokation(BytecodeLoc.NONE,
                null, reference, Literal.NULL, owner, true, arguments,
                Collections.<Boolean>emptyList());
        ConstructorInvokationSimple expression = new ConstructorInvokationSimple(
                BytecodeLoc.NONE, invocation, type, type, arguments);
        assertEquals("new sample.Target((byte)7, (short)300, 4, 5, 6)",
                ToStringDumper.toString(expression));
    }
}

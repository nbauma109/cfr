package org.benf.cfr.test;

import org.benf.cfr.reader.bytecode.analysis.loc.BytecodeLoc;
import org.benf.cfr.reader.bytecode.analysis.opgraph.InstrIndex;
import org.benf.cfr.reader.bytecode.analysis.opgraph.Op03SimpleStatement;
import org.benf.cfr.reader.bytecode.analysis.opgraph.op3rewriters.EclipseLoops;
import org.benf.cfr.reader.bytecode.analysis.parse.Statement;
import org.benf.cfr.reader.bytecode.analysis.parse.expression.BooleanExpression;
import org.benf.cfr.reader.bytecode.analysis.parse.expression.Literal;
import org.benf.cfr.reader.bytecode.analysis.parse.statement.IfStatement;
import org.benf.cfr.reader.bytecode.analysis.parse.statement.Nop;
import org.benf.cfr.reader.bytecode.analysis.parse.statement.ReturnValueStatement;
import org.benf.cfr.reader.bytecode.analysis.parse.utils.BlockIdentifier;
import org.benf.cfr.reader.bytecode.analysis.parse.utils.BlockType;
import org.benf.cfr.reader.bytecode.analysis.types.RawJavaType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class EclipseLoopGuardTest {
    @Test
    void leavesNonMatchingControlFlowUntouched() {
        for (Guard guard : Guard.values()) {
            Op03SimpleStatement conditional = node(1, ifStatement());
            Op03SimpleStatement earlyReturn = node(2, guard == Guard.NOT_RETURN
                    ? new Nop() : new ReturnValueStatement(BytecodeLoc.NONE, Literal.FALSE,
                    RawJavaType.BOOLEAN));
            Set<BlockIdentifier> bodyBlocks = guard == Guard.DIFFERENT_BLOCK
                    ? Collections.singleton(new BlockIdentifier(1, BlockType.TRYBLOCK))
                    : Collections.<BlockIdentifier>emptySet();
            Op03SimpleStatement body = new Op03SimpleStatement(bodyBlocks, new Nop(), new InstrIndex(3));
            Op03SimpleStatement test = node(4, guard == Guard.NOT_CONDITIONAL ? new Nop() : ifStatement());
            Op03SimpleStatement after = node(5, new Nop());
            Op03SimpleStatement tail = node(6, new ReturnValueStatement(BytecodeLoc.NONE,
                    Literal.TRUE, RawJavaType.BOOLEAN));

            connect(conditional, guard == Guard.WRONG_FALLTHROUGH ? body : earlyReturn);
            connect(conditional, guard == Guard.BACKWARD_TEST ? body : test);
            if (guard != Guard.NO_BODY_SOURCE) connect(body, test);
            connect(test, guard == Guard.WRONG_TEST_EXIT ? tail : after);
            if (guard != Guard.ONE_TEST_TARGET) connect(test,
                    guard == Guard.WRONG_LOOP_BODY ? tail : body);
            if (guard == Guard.EXTERNAL_LATE_SOURCE) connect(tail, test);
            if (guard == Guard.RETURN_HAS_TARGET) connect(earlyReturn, after);
            List<Op03SimpleStatement> statements = new ArrayList<>(Arrays.asList(
                    conditional, earlyReturn, body, test, after, tail));
            if (guard == Guard.TEST_NOT_IN_LIST) statements.remove(test);

            List<Op03SimpleStatement> original = new ArrayList<>(statements);
            List<List<Op03SimpleStatement>> targets = new ArrayList<>();
            List<List<Op03SimpleStatement>> sources = new ArrayList<>();
            List<Statement> originalStatements = new ArrayList<>();
            for (Op03SimpleStatement statement : original) {
                targets.add(new ArrayList<>(statement.getTargets()));
                sources.add(new ArrayList<>(statement.getSources()));
                originalStatements.add(statement.getStatement());
            }

            EclipseLoops.eclipseLoopPass(statements);

            assertEquals(original, statements, guard.name());
            for (int i = 0; i < original.size(); i++) {
                assertSame(originalStatements.get(i), original.get(i).getStatement(), guard.name());
                assertEquals(targets.get(i), original.get(i).getTargets(), guard.name());
                assertEquals(sources.get(i), original.get(i).getSources(), guard.name());
            }
        }
    }

    private static IfStatement ifStatement() {
        return new IfStatement(BytecodeLoc.NONE, BooleanExpression.TRUE);
    }

    private static Op03SimpleStatement node(int index, Statement statement) {
        return new Op03SimpleStatement(Collections.<BlockIdentifier>emptySet(), statement,
                new InstrIndex(index));
    }

    private static void connect(Op03SimpleStatement from, Op03SimpleStatement to) {
        from.addTarget(to);
        to.addSource(from);
    }

    private enum Guard {
        NOT_RETURN, WRONG_FALLTHROUGH, RETURN_HAS_TARGET, BACKWARD_TEST, NOT_CONDITIONAL,
        ONE_TEST_TARGET, WRONG_LOOP_BODY, DIFFERENT_BLOCK, WRONG_TEST_EXIT,
        TEST_NOT_IN_LIST, NO_BODY_SOURCE, EXTERNAL_LATE_SOURCE
    }
}

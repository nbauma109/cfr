package org.benf.cfr.reader.entities.classfilehelpers;

import org.benf.cfr.reader.state.DCCommonState;
import org.benf.cfr.reader.util.getopt.OptionsImpl;
import org.benf.cfr.reader.util.output.ToStringDumper;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HeaderWithoutPackageTest {
    @Test
    void suppressesHeaderWithoutEmittingPackageWhenNotRequested() {
        OptionsImpl options = new OptionsImpl(Collections.singletonMap(
                OptionsImpl.SHOW_CFR_HEADER.getName(), "false"));
        ClassFileDumperNormal dumper = new ClassFileDumperNormal(new DCCommonState(options, null));
        ToStringDumper output = new ToStringDumper();

        // No ClassFile is needed when neither the banner nor the package is requested.
        dumper.dumpTopHeader(null, output, false);
        assertEquals("", output.toString());
    }
}

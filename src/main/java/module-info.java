module org.qbicc.binfile {
    requires io.smallrye.common.io;

    exports org.qbicc.binfile;
    exports org.qbicc.binfile.elf;
    exports org.qbicc.binfile.macho;
    exports org.qbicc.binfile.coff;
    exports org.qbicc.binfile.xcoff;

    opens org.qbicc.binfile to org.qbicc.binfile.test;
    opens org.qbicc.binfile.elf to org.qbicc.binfile.test;
    opens org.qbicc.binfile.macho to org.qbicc.binfile.test;
    opens org.qbicc.binfile.coff to org.qbicc.binfile.test;
    opens org.qbicc.binfile.xcoff to org.qbicc.binfile.test;
}

package com.simbaproduz.shadow;

final class SMBShadowProgramRestore {
    interface Operations {
        void smbForget();
        void smbBindZero();
        void smbBindTracked(int program);
    }

    static void smbRestore(int previousProgram, Operations operations) {
        if (operations == null) throw new IllegalArgumentException("missing_operations");
        operations.smbForget();
        if (previousProgram == 0) operations.smbBindZero();
        else operations.smbBindTracked(previousProgram);
    }
}

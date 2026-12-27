       IDENTIFICATION DIVISION.
       PROGRAM-ID. DRIVER.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       *> Display working fields (converted from COMP-3/COMP-5 for DISPLAY)
       01  WS-DISP-DEC     PIC S9(12)V99.
       01  WS-DISP-INT     PIC S9(12).
       
       *> CALCINT linkage fields
       01  WS-PRINCIPAL    PIC S9(9)V99 COMP-3.
       01  WS-RATE         PIC S9V9(4) COMP-3.
       01  WS-YEARS        PIC S9(9) COMP-5.
       01  WS-INTEREST     PIC S9(9)V99 COMP-3.
       
       *> BINTEST linkage fields
       01  WS-BIN-IN       PIC S9(9) COMP-5.
       01  WS-BIN-OUT      PIC S9(9) COMP-5.
       
       *> PACKTEST linkage fields
       01  WS-PACK-IN      PIC S9(5)V99 COMP-3.
       01  WS-PACK-OUT     PIC S9(5)V99 COMP-3.
       
       *> ACCTSTATE linkage fields
       01  WS-ACTION       PIC S9(9) COMP-5.
       01  WS-CTX          PIC X(64).
       01  WS-CTX-REDEF    REDEFINES WS-CTX.
           05  WS-ACCT-NUM   PIC 9(6).
           05  WS-ACCT-BAL   PIC S9(7)V99 COMP-3.
           05  WS-ACCT-STAT  PIC X(2).
           05  WS-FILLER     PIC X(51).
       
       *> LOOPCALC linkage fields
       01  WS-START        PIC S9(9)V99 COMP-3.
       01  WS-LC           PIC S9(9) COMP-5.
       01  WS-STEP         PIC S9(9)V99 COMP-3.
       01  WS-RESULT       PIC S9(9)V99 COMP-3.
       
       PROCEDURE DIVISION.
       DISPLAY "=== COBOL DRIVER OUTPUT ===".
       DISPLAY " ".
       
       *>----------------------------------------------------------------------------*
       *> CALCINT Tests
       *>----------------------------------------------------------------------------*
       DISPLAY "--- CALCINT ---".
       
       *> Test 1: Positive
       MOVE 1000.00 TO WS-PRINCIPAL
       MOVE 0.0500 TO WS-RATE
       MOVE 10 TO WS-YEARS
       MOVE 0 TO WS-INTEREST
       CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
       MOVE WS-INTEREST TO WS-DISP-DEC
       DISPLAY "  principal=1000.00 rate=0.0500 years=10 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *> Test 2: Negative principal
       MOVE -100.00 TO WS-PRINCIPAL
       MOVE 0.0500 TO WS-RATE
       MOVE 1 TO WS-YEARS
       MOVE 0 TO WS-INTEREST
       CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
       MOVE WS-INTEREST TO WS-DISP-DEC
       DISPLAY "  principal=-100.00 rate=0.0500 years=1 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *> Test 3: Zero rate
       MOVE 5000.00 TO WS-PRINCIPAL
       MOVE 0.0000 TO WS-RATE
       MOVE 5 TO WS-YEARS
       MOVE 0 TO WS-INTEREST
       CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
       MOVE WS-INTEREST TO WS-DISP-DEC
       DISPLAY "  principal=5000.00 rate=0.0000 years=5 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *> Test 4: Zero years
       MOVE 2500.00 TO WS-PRINCIPAL
       MOVE 0.0750 TO WS-RATE
       MOVE 0 TO WS-YEARS
       MOVE 0 TO WS-INTEREST
       CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
       MOVE WS-INTEREST TO WS-DISP-DEC
       DISPLAY "  principal=2500.00 rate=0.0750 years=0 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *> Test 5: Halfway rounding (positive)
       MOVE 1.00 TO WS-PRINCIPAL
       MOVE 0.0050 TO WS-RATE
       MOVE 1 TO WS-YEARS
       MOVE 0 TO WS-INTEREST
       CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
       MOVE WS-INTEREST TO WS-DISP-DEC
       DISPLAY "  principal=1.00 rate=0.0050 years=1 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *> Test 6: Halfway rounding (negative)
       MOVE -1.00 TO WS-PRINCIPAL
       MOVE 0.0050 TO WS-RATE
       MOVE 1 TO WS-YEARS
       MOVE 0 TO WS-INTEREST
       CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
       MOVE WS-INTEREST TO WS-DISP-DEC
       DISPLAY "  principal=-1.00 rate=0.0050 years=1 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *> Test 7: Max values (no overflow)
       MOVE 10000.00 TO WS-PRINCIPAL
       MOVE 1.0000 TO WS-RATE
       MOVE 100 TO WS-YEARS
       MOVE 0 TO WS-INTEREST
       CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
       MOVE WS-INTEREST TO WS-DISP-DEC
       DISPLAY "  principal=10000.00 rate=1.0000 years=100 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *> Test 8: ON SIZE ERROR
       MOVE 999999999.99 TO WS-PRINCIPAL
       MOVE 9.9999 TO WS-RATE
       MOVE 99999 TO WS-YEARS
       MOVE 0 TO WS-INTEREST
       CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
       MOVE WS-INTEREST TO WS-DISP-DEC
        DISPLAY "  principal=999999999.99 rate=9.9999 years=99999 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
        
        *> Test 9: Max principal, rate 1.0000
        MOVE 999999999.99 TO WS-PRINCIPAL
        MOVE 1.0000 TO WS-RATE
        MOVE 1 TO WS-YEARS
        MOVE 0 TO WS-INTEREST
        CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
        MOVE WS-INTEREST TO WS-DISP-DEC
        DISPLAY "  principal=999999999.99 rate=1.0000 years=1 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
        
        *> Test 10: Min principal, rate 1.0000
        MOVE -999999999.99 TO WS-PRINCIPAL
        MOVE 1.0000 TO WS-RATE
        MOVE 1 TO WS-YEARS
        MOVE 0 TO WS-INTEREST
        CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
        MOVE WS-INTEREST TO WS-DISP-DEC
        DISPLAY "  principal=-999999999.99 rate=1.0000 years=1 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
        
        *> Test 11: Rate just over 1.0 (overflow)
        MOVE 999999999.99 TO WS-PRINCIPAL
        MOVE 1.0001 TO WS-RATE
        MOVE 1 TO WS-YEARS
        MOVE 0 TO WS-INTEREST
        CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
        MOVE WS-INTEREST TO WS-DISP-DEC
        DISPLAY "  principal=999999999.99 rate=1.0001 years=1 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
        
        *> Test 12: Tiny principal, max rate
        MOVE 0.01 TO WS-PRINCIPAL
        MOVE 9.9999 TO WS-RATE
        MOVE 1 TO WS-YEARS
        MOVE 0 TO WS-INTEREST
        CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
        MOVE WS-INTEREST TO WS-DISP-DEC
        DISPLAY "  principal=0.01 rate=9.9999 years=1 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
        
        *> Test 13: Below halfway rounding positive 0.0049
        MOVE 1.00 TO WS-PRINCIPAL
        MOVE 0.0049 TO WS-RATE
        MOVE 1 TO WS-YEARS
        MOVE 0 TO WS-INTEREST
        CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
        MOVE WS-INTEREST TO WS-DISP-DEC
        DISPLAY "  principal=1.00 rate=0.0049 years=1 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
        
        *> Test 14: Below halfway rounding negative -0.0049
        MOVE -1.00 TO WS-PRINCIPAL
        MOVE 0.0049 TO WS-RATE
        MOVE 1 TO WS-YEARS
        MOVE 0 TO WS-INTEREST
        CALL "CALCINT" USING WS-PRINCIPAL WS-RATE WS-YEARS WS-INTEREST
        MOVE WS-INTEREST TO WS-DISP-DEC
        DISPLAY "  principal=-1.00 rate=0.0049 years=1 -> interest=" WS-DISP-DEC " rc=" RETURN-CODE
        
        *>----------------------------------------------------------------------------*
        *> BINTEST Tests (COMP-5 round-trip)
       *>----------------------------------------------------------------------------*
       DISPLAY " ".
       DISPLAY "--- BINTEST ---".
       
       *> Test 1: Positive
       MOVE 100 TO WS-BIN-IN
       MOVE 0 TO WS-BIN-OUT
       CALL "BINTEST" USING WS-BIN-IN WS-BIN-OUT
       MOVE WS-BIN-OUT TO WS-DISP-INT
       DISPLAY "  input=100 -> output=" WS-DISP-INT " rc=" RETURN-CODE
       
       *> Test 2: Negative
       MOVE -100 TO WS-BIN-IN
       MOVE 0 TO WS-BIN-OUT
       CALL "BINTEST" USING WS-BIN-IN WS-BIN-OUT
       MOVE WS-BIN-OUT TO WS-DISP-INT
       DISPLAY "  input=-100 -> output=" WS-DISP-INT " rc=" RETURN-CODE
       
       *> Test 3: Zero
       MOVE 0 TO WS-BIN-IN
       MOVE 0 TO WS-BIN-OUT
       CALL "BINTEST" USING WS-BIN-IN WS-BIN-OUT
       MOVE WS-BIN-OUT TO WS-DISP-INT
       DISPLAY "  input=0 -> output=" WS-DISP-INT " rc=" RETURN-CODE
       
       *> Test 4: Max
       MOVE 999999999 TO WS-BIN-IN
       MOVE 0 TO WS-BIN-OUT
       CALL "BINTEST" USING WS-BIN-IN WS-BIN-OUT
       MOVE WS-BIN-OUT TO WS-DISP-INT
       DISPLAY "  input=999999999 -> output=" WS-DISP-INT " rc=" RETURN-CODE
       
       *>----------------------------------------------------------------------------*
       *> PACKTEST Tests (COMP-3 round-trip)
       *>----------------------------------------------------------------------------*
       DISPLAY " ".
       DISPLAY "--- PACKTEST ---".
       
       *> Test 1: Positive
       MOVE 12345.67 TO WS-PACK-IN
       MOVE 0.00 TO WS-PACK-OUT
       CALL "PACKTEST" USING WS-PACK-IN WS-PACK-OUT
       MOVE WS-PACK-OUT TO WS-DISP-DEC
       DISPLAY "  input=12345.67 -> output=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *> Test 2: Negative
       MOVE -12345.67 TO WS-PACK-IN
       MOVE 0.00 TO WS-PACK-OUT
       CALL "PACKTEST" USING WS-PACK-IN WS-PACK-OUT
       MOVE WS-PACK-OUT TO WS-DISP-DEC
       DISPLAY "  input=-12345.67 -> output=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *> Test 3: Zero
       MOVE 0.00 TO WS-PACK-IN
       MOVE 0.00 TO WS-PACK-OUT
       CALL "PACKTEST" USING WS-PACK-IN WS-PACK-OUT
       MOVE WS-PACK-OUT TO WS-DISP-DEC
       DISPLAY "  input=0.00 -> output=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *>----------------------------------------------------------------------------*
       *> ACCTSTATE Tests (COBOL context/state)
       *>----------------------------------------------------------------------------*
       DISPLAY " ".
       DISPLAY "--- ACCTSTATE ---".
       
       *> Test 1: INIT (action=1)
       MOVE 1 TO WS-ACTION
       MOVE SPACES TO WS-CTX
       CALL "ACCTSTATE" USING WS-ACTION WS-CTX
       DISPLAY "  action=1 -> acctNum=" WS-ACCT-NUM " acctBal=" WS-ACCT-BAL " acctStat=" WS-ACCT-STAT " rc=" RETURN-CODE
       
       *> Test 2: READ (action=2)
       MOVE 2 TO WS-ACTION
       CALL "ACCTSTATE" USING WS-ACTION WS-CTX
       DISPLAY "  action=2 -> acctStat=" WS-ACCT-STAT " rc=" RETURN-CODE
       
       *> Test 3: UPDATE (action=3)
       MOVE 3 TO WS-ACTION
       CALL "ACCTSTATE" USING WS-ACTION WS-CTX
       DISPLAY "  action=3 -> acctStat=" WS-ACCT-STAT " rc=" RETURN-CODE
       
       *> Test 4: Invalid action (action=99)
       MOVE 99 TO WS-ACTION
       CALL "ACCTSTATE" USING WS-ACTION WS-CTX
       DISPLAY "  action=99 -> acctStat=" WS-ACCT-STAT " rc=" RETURN-CODE
       
       *>----------------------------------------------------------------------------*
       *> LOOPCALC Tests
       *>----------------------------------------------------------------------------*
       DISPLAY " ".
       DISPLAY "--- LOOPCALC ---".
       
       *> Test 1: Basic (start=100.00, lc=5, step=10.50 -> 152.50)
       MOVE 100.00 TO WS-START
       MOVE 5 TO WS-LC
       MOVE 10.50 TO WS-STEP
       MOVE 0.00 TO WS-RESULT
       CALL "LOOPCALC" USING WS-START WS-LC WS-STEP WS-RESULT
       MOVE WS-RESULT TO WS-DISP-DEC
       DISPLAY "  start=100.00 lc=5 step=10.50 -> result=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *> Test 2: Zero count (start=42.50, lc=0, step=1.00 -> 42.50)
       MOVE 42.50 TO WS-START
       MOVE 0 TO WS-LC
       MOVE 1.00 TO WS-STEP
       MOVE 0.00 TO WS-RESULT
       CALL "LOOPCALC" USING WS-START WS-LC WS-STEP WS-RESULT
       MOVE WS-RESULT TO WS-DISP-DEC
       DISPLAY "  start=42.50 lc=0 step=1.00 -> result=" WS-DISP-DEC " rc=" RETURN-CODE
       
       *> Test 3: Zero step (start=50.00, lc=10, step=0.00 -> 50.00)
       MOVE 50.00 TO WS-START
       MOVE 10 TO WS-LC
       MOVE 0.00 TO WS-STEP
       MOVE 0.00 TO WS-RESULT
       CALL "LOOPCALC" USING WS-START WS-LC WS-STEP WS-RESULT
       MOVE WS-RESULT TO WS-DISP-DEC
       DISPLAY "  start=50.00 lc=10 step=0.00 -> result=" WS-DISP-DEC " rc=" RETURN-CODE
       
       DISPLAY " ".
       DISPLAY "=== END OF DRIVER OUTPUT ===".
       GOBACK.

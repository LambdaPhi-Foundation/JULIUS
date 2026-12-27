       IDENTIFICATION DIVISION.
       PROGRAM-ID. ACCTSTATE.
       DATA DIVISION.
       LINKAGE SECTION.
       01  ACTION-CODE    PIC S9(9) COMP-5.
       01  CTX-DATA       PIC X(64).
       01  CTX-REDEF      REDEFINES CTX-DATA.
           05  ACCT-NUM   PIC 9(6).
           05  ACCT-BAL   PIC S9(7)V99 COMP-3.
           05  ACCT-STAT  PIC X(2).
           05  FILLER     PIC X(51).
       PROCEDURE DIVISION USING ACTION-CODE CTX-DATA.
           EVALUATE ACTION-CODE
               WHEN 1
                   MOVE 1001 TO ACCT-NUM
                   MOVE 0 TO ACCT-BAL
                   MOVE 'IN' TO ACCT-STAT
               WHEN 2
                   MOVE 'RD' TO ACCT-STAT
               WHEN 3
                   MOVE 'UP' TO ACCT-STAT
               WHEN OTHER
                   MOVE 'ER' TO ACCT-STAT
           END-EVALUATE
           GOBACK.

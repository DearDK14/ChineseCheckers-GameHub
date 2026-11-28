package tests;

public class AllTests {

    public static void main(String[] args) {

        System.out.println("Running BoardTest...");
        SimpleTest.run(BoardTest.class);

        System.out.println("Running MoveValidatorTest...");
        SimpleTest.run(MoveValidatorTest.class);

        System.out.println("Running ChineseCheckersGameTest...");
        SimpleTest.run(ChineseCheckersGameTest.class);

        System.out.println("Running AuthManagerTest...");
        SimpleTest.run(AuthManagerTest.class);

        System.out.println("Running StatsManagerTest...");
        SimpleTest.run(StatsManagerTest.class);

        System.out.println("Running RoomManagerTest...");
        SimpleTest.run(RoomManagerTest.class);

        System.out.println("Running ProtocolIntegrationTest...");
        SimpleTest.run(ProtocolIntegrationTest.class);

        System.out.println("Running CompleteChineseCheckersRulesTest...");
        SimpleTest.run(CompleteChineseCheckersRulesTest.class);

        SimpleTest.printSummary();

        if (SimpleTest.anyFailures()) {
            System.exit(1);
        } else {
            System.exit(0);
        }
    }
}

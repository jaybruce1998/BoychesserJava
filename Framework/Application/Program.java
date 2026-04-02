package Framework.Application;

public class Program {
    public static void main(String[] args) {
        System.out.println("Chess Challenge - Starting game..");
        ConsoleChessGame game = new ConsoleChessGame();
        game.start();
    }
}

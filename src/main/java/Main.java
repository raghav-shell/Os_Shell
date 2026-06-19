import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("$ ");
            String input = scanner.nextLine();
            if (input.equals("exit")) {
                System.exit(0);
            } else if (input.startsWith("exit ")) {
                System.exit(Integer.parseInt(input.substring(5).trim()));
            }
            System.out.println(input + ": command not found");
        }
    }
}

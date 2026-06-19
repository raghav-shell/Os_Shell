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
            } else if (input.equals("echo")) {
                System.out.println();
            } else if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
            } else {
                System.out.println(input + ": command not found");
            }
        }
    }
}

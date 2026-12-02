import java.io.Console;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.util.Scanner;

public class AdminClient {
    private static AdminClientDHKE _clientProcessor;
    public static void main(String[] args){

        String username, password, serverIP, portNumber;

        Scanner scanner = new Scanner(System.in);
        System.out.println("Magus: The Awakening Admin Client");
        System.out.println("=================================");
        InetAddress serverAddress = ObtainServerAddress(scanner);
        int port = ObtainServerPort(scanner);

        _clientProcessor = new AdminClientDHKE(serverAddress, port);

        return;
        /*
        Console console = System.console();
        if(console == null){
            System.out.print("Password: ");
            password = scanner.nextLine();
        }
        else{
            char[] passwordCharacters = console.readPassword("Password: ");
            password = new String(passwordCharacters);
        }
        */
    }
    private static InetAddress ObtainServerAddress(Scanner scanner){
        while (true){
            System.out.print("Server IP address or hostname: ");
            String candidate = scanner.nextLine();
            try{
                return InetAddress.getByName(candidate);
            }
            catch(Exception ex){
                System.out.println("Invalid IP address or hostname.");
            }
        }
    }
    private static int ObtainServerPort(Scanner scanner){
        while (true){
            System.out.print("Server port number: ");
            String candidate = scanner.nextLine();
            try{
                int port = Integer.parseInt(candidate);
                if(port > 0 && port <= 65535){
                    return port;
                }
            }
            catch(Exception ex){
                System.out.println("Invalid port number.");
            }
        }
    }

}

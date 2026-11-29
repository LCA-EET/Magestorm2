import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

public class ServerParams {
    public static String ExecutionDirectory;
    public static String LogFilePath;
    public static String ErrorFilePath;
    public static String DebugFilePath;
    public static String ChatFilePath;
    public static String EmailCredsPath;
    public static byte[] ExpectedClientVersion;
    public static byte[] UpdateURL;
    public static long IngameInactivityWarning = 30000;
    public static long IngameInactivityDisconnect = 60000; // default one minute. Overriden by whatever is defind in serverparams.txt
    public static long PregameInactivity = 60000;
    public static byte TickInterval = 10;
    public static byte MaxMatches = 20;
    public static float ExpMultiplier = 1.0f;
    public static byte PollingFactor = 5;
    public static byte Encryption = 0;
    public static short DHKEListeningPort;
    public static short DHKEKeyLength;
    public static short PregameListeningPort;
    public static short AdminListeningPort;
    public static byte QMEnabled = 0;
    public static byte[] DiscordBytes;
    public static void LoadParams(String paramFilePath){
        ExecutionDirectory = System.getProperty("user.dir");
        System.out.println("Loading parameters from " + paramFilePath);
        System.out.println("Time since epoch: " + System.currentTimeMillis());
        File paramFile = new File(paramFilePath);
        Scanner paramScanner = null;
        try {
            paramScanner = new Scanner(paramFile);
            Main.Debug = Boolean.parseBoolean(paramScanner.nextLine());
            DHKEListeningPort = Short.parseShort(paramScanner.nextLine());
            DHKEKeyLength = Short.parseShort(paramScanner.nextLine());
            PregameListeningPort = Short.parseShort(paramScanner.nextLine());
            AdminListeningPort = Short.parseShort(paramScanner.nextLine());
            Database.Init(paramScanner.nextLine(), paramScanner.nextLine(),
                    paramScanner.nextLine(), paramScanner.nextLine());
            EmailCredsPath = paramScanner.nextLine();
            ProfanityChecker.Init(paramScanner.nextLine());
            ErrorFilePath = paramScanner.nextLine();
            LogFilePath = paramScanner.nextLine();
            DebugFilePath = paramScanner.nextLine();
            ChatFilePath = paramScanner.nextLine();
            IngameInactivityWarning = Long.parseLong(paramScanner.nextLine());
            IngameInactivityDisconnect = Long.parseLong(paramScanner.nextLine());
            PregameInactivity = Long.parseLong(paramScanner.nextLine());
            Encryption = Byte.parseByte(paramScanner.nextLine());
            TickInterval = Byte.parseByte(paramScanner.nextLine());
            PollingFactor = Byte.parseByte(paramScanner.nextLine());
            MaxMatches = Byte.parseByte(paramScanner.nextLine());
            ExpMultiplier = Float.parseFloat(paramScanner.nextLine());
            QMEnabled = Byte.parseByte(paramScanner.nextLine());
            DiscordBytes = ByteUtils.UTF8toBytes(paramScanner.nextLine());
            ExpectedClientVersion = ByteUtils.UTF8toBytes(paramScanner.nextLine());
            UpdateURL = ByteUtils.UTF8toBytes(paramScanner.nextLine());
            Packets.BuildVersionCheckPacket();
            System.out.println("Log file: " + LogFilePath);
            System.out.println("Error file: " + ErrorFilePath);
            System.out.println("Debug file: " + DebugFilePath);
            Main.InitLog();
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }
    }
}

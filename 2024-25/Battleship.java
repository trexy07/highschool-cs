import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Scanner;

import drawing.*;
import input.RawConsoleInput;

public class Battleship {

    private static       Board    p1;
    private static       Board    p2;
    private static       Board    currentPlayer;
    private static       Board    otherPlayer;
    private static       DataOutputStream save;

    private static       int      sizeX       = 0;
    private static       int      sizeY       = 0;
    private static       int      lineCount   = 0;
    private static       String   hitResult    = "0";
    
    private static       boolean  moved       = false;
    private static       boolean  clear       = false;

    public  static final int      CYCLE_DELAY = 100; // responsiveness
    public  static final int      BLINK_RATE  = 300; // icon blink rate
    public  static final int      RENDER_RATE = 1000;// background move rate
    
    public  static final Thread renderingThread = new Thread(() -> { // render (background) thread
        // Perlinv2      p           = new Perlinv2(sizeX, sizeY-1);
        Noise      p           = new Noise(sizeX, sizeY-1); // background pattern

        int         cycleTime   = 0;
        boolean     turn        = true; // where to render the target
        
        String[][]  output      = p1.printBoard(true);
        String[][]  canvas      = Board.overlayBoard(sizeX,sizeY-1,  sizeX / 4 - 5, (sizeY-1) / 2 - 5, output);

        output = p2.printBoard(false);
        canvas = Board.overlayBoard(3 * sizeX / 4 - 5, (sizeY-1) / 2 - 5, canvas, output);


        while (true) {
            try   {
                String render;

                // H move cursor to top left
                // 2j clear screen
                // 32m green text
                String prefix = "\033[H\033[2J\033[32m-" + hitResult.substring(1) + " General " + currentPlayer.name + "! Use wasd to move target, then hit enter to fire.\n";
                    
                if (sizeY>sizeX/2){ // render vertically 
                    // render player 1
                    output = p1.printBoardName((p1==currentPlayer) ? turn:false);
                    canvas = Board.overlayBoard(sizeX, sizeY-1, sizeX / 2 - 5, (sizeY-1) / 4 - 6,output);
                    // and player 2
                    output = p2.printBoardName((p2==currentPlayer) ? turn:false);
                    canvas = Board.overlayBoard(sizeX / 2 - 5, 3 * (sizeY-1) / 4  - 6, canvas, output);
                    
                } else { // render horizontally
                    // render player 1
                    output = p1.printBoardName((p1==currentPlayer) ? turn:false);
                    canvas = Board.overlayBoard(sizeX,sizeY-1,sizeX / 4 - 5, (sizeY-1) / 2 - 6, output);
                    // and player 2
                    output = p2.printBoardName((p2==currentPlayer) ? turn:false);
                    canvas = Board.overlayBoard(3 * sizeX / 4 - 5, (sizeY-1) / 2 - 6, canvas, output);
                }


                if (cycleTime % RENDER_RATE == 0) { // update the background
                    render = p.nextFrame(canvas);
                    System.out.print(prefix + render.substring(0, render.length()-5)+"\033[0m"); // skip the last character
                    System.out.flush();
                    
                } else if (moved)                 { // just update the boards
                    render = p.render(canvas);
                    System.out.print(prefix + render.substring(0, render.length()-5)+"\033[0m");// skip the last character
                    System.out.flush();
                }
                moved = false; // board update has been done

                cycleTime += CYCLE_DELAY;
                Thread.sleep(CYCLE_DELAY); // wait for next cycle
            } catch (InterruptedException e) { // end of game
                // render one last time
                if (sizeY>sizeX/2) { //vertical
                    output = p1.printBoardName(false);
                    canvas = Board.overlayBoard(sizeX, sizeY-1, sizeX / 2 - 5, (sizeY-1) / 4 - 6,output);

                    output = p2.printBoardName(false);
                    canvas = Board.overlayBoard(sizeX / 2 - 5, 3 * (sizeY-1) / 4 - 6, canvas, output);
                    
                } else             { //horizontal
                    output = p1.printBoardName(false);
                    canvas = Board.overlayBoard(sizeX,sizeY-1,sizeX / 4 - 5, (sizeY-1) / 2 - 6, output);

                    output = p2.printBoardName(false);
                    canvas = Board.overlayBoard(3 * sizeX / 4 - 5, (sizeY-1) / 2 - 6, canvas, output);
                }

                String render = p.nextFrame(canvas);

                System.out.print(render.substring(0, render.length()-5)+"\033[0m"); // skip the last character
                System.out.flush();
                clear=true; // make sure the drawing thread is complete
                break; // end the thread
            }
        }
    });

    public static void main(String[] args) {
        
        // find terminal size
        try                                            {
            int[] terminalSize = TerminalSize.getTerminalSize(); // import from other file
            sizeX = terminalSize[1] / 2;
            sizeY = terminalSize[0];
            // System.out.println("Terminal size: " + sizeX*2 + "x" + sizeY);
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }


        // minimum terminal sizes: 44:13 or 11:25 
        if ((sizeX <44 || sizeY < 13 ) && (sizeX < 22 || sizeY<25)) {
            System.out.println("\033[32mThe Terminal is too small; current size is " + sizeX + ":" + sizeY+ "\nminimum size is 44:13 or 22:25\033[0m");
            return;
        }

        // starting escape codes
        // H return cursor to top left
        // 2J clear screen
        System.out.print("\033[H\033[2J");
        // get player names or skip to debug
        if ("run" == "debug") {
            try{
                new File("save.bin").createNewFile();
                save = new DataOutputStream(new FileOutputStream("save.bin"));
            } catch (IOException e){
                System.out.println("File not found");
            }
            p1   = new Board("player1",save);
            p2   = new Board("player2",save);
            currentPlayer = p1;
            otherPlayer = p2;
            p1.side(true);
            p2.side(false);

        } else               { // player names
            Scanner scan = new Scanner(System.in); // Create a Scanner obj

            File saveFile = new File("save.bin");
            boolean load = false;
            if (saveFile.exists() ) {
                System.out.print("\033[32mdo you want to load the save of the game? (y/N)\033[0m");
                String saveGame = scan.nextLine(); // Read user input
                if (saveGame.equals("y") || saveGame.equals("Y")) {
                    byte[] savedData = Files.readAllBytes(saveFile.toPath());

                    if (savedData[savedData.length-1] == 255){
                        System.out.println("game completed");
                    } else {
                        load=true;
              
                        List<byte[]> segments = new ArrayList<>();
                    
                        List<Byte> temp = new ArrayList<>();
                        
                        for (byte b : savedData) {
                            if (b == 127) {
                                // System.out.println(temp.toArray(new Byte[6]).getClass());
                                // segments.add(temp.toArray(new byte[6]));
                                byte[] segment = new byte[temp.size()];
                                for (int i = 0; i < temp.size(); i++) {
                                    segment[i] = temp.get(i);
                                }
                                segments.add(segment);

                                temp.clear();
                            
                                // byte[] segment = new byte[segments.size()];
                                // for (int i = 0; i < segments.size(); i++) {
                                //     segment[i] = segments.get(i);
                                // }
                                // segments.add(segment);
                            } else {
                                // temp.add(b);
                                temp.add((Byte) b);
                                // System.out.println(b);
                            }
                        }

                        byte[] tempSegment = new byte[temp.size()];
                        for (int i = 0; i < temp.size(); i++) {
                            tempSegment[i] = temp.get(i);
                        }
                        segments.add(tempSegment);

                        // get the player names
                        String name1= new String(segments.get(0),StandardCharsets.US_ASCII);
                        String name2= new String(segments.get(2),StandardCharsets.US_ASCII);

                        // get the ship placement
                        String[] ships= new String[2];
                        for (int s =1; s<4; s+=2) {
                            byte[] segment = segments.get(s);
                            ships[(s-1)/2] = "";
                            for (int i = 0; i <5; i++) {
                                int rotation = (segment[i] < 0) ? 1 : 0;

                                // remove rotation bit
                                int value = segment[i] - (rotation * -128);

                                // get x and y
                                int y = value / 10;
                                int x = value % 10;

                                
                                // System.out.println("x: " + x);
                                // System.out.println("y: " + y);
                                // System.out.println("rot: " + rotation);
                                ships[(s-1)/2] += x +""+ y +""+ rotation;
                            }
                        }




                    }
                }
            } 
            
            if (!load) {
                // ask to save
                System.out.print("\033[32mdo you want to save the game? (y/N)\033[0m");
                String saveGame = scan.nextLine(); // Read user input
                if (saveGame.equals("y") || saveGame.equals("Y")) {
                    try {
                        
                        // new File("save.bin").createNewFile();
                        saveFile.createNewFile();
                        save = new DataOutputStream(new FileOutputStream("save.bin"));
                        
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
                

                System.out.print("\033[32m");
                rollingPrint("Japan’s navy under control of General... ");
                System.out.println("(input player 1 name)");

                String name1 = scan.nextLine(); // Read user input
                if (save==null){
                    p1 = new Board(name1);
                }else{
                    p1 = new Board(name1, save);
                }
                p1.side(true);
                currentPlayer = p1;

                System.out.print("\033[H\033[2J");
                System.out.flush();            
                System.out.println("\033[32mJapan’s navy under control of General " + name1 + ".");
                
                lineCount=0;
                rollingPrint("The battle ships anchor off the coast of Pearl Harbor, Hawaii.\nGeneral... ");
                System.out.println("(input player 2 name)");

                String name2 = scan.nextLine(); // Read user input
                if (save==null){
                    p2 = new Board(name2);
                }else{
                    p2 = new Board(name2, save);
                }
                p2.side(false);
                otherPlayer = p2;

                System.out.print("\033[H\033[2J");
                System.out.flush();

                System.out.println("Japan’s navy under control of General " + name1 + ".");
                System.out.print("The battle ships anchor off the coast of Pearl Harbor, Hawaii.\nGeneral " + name2);
                
                lineCount=8+name2.length();
                rollingPrint(" sits unaware of the looming attack on their ships.\nGeneral " +
                    name1 + " has the advantage to attack first.\nThe harbor is fogged over, General " +
                    name1 + " is tasked with picking targets.\n\n-General " +
                    name1 + "! Use wasd to move target, then hit enter to fire.\n");
            }
        }


        System.out.println("----starting----");
        if (save!=null){
            try{
                save.writeLong(System.currentTimeMillis()); // game start time
            } catch (IOException e){
                e.printStackTrace();
            }
        }

        renderingThread.setDaemon(true);
        renderingThread.start();

        // escape codes for mouse
        // ?1000h mouse reporting
        // ?1006h mouse format
        System.out.print("\033[?1000h\033[?1006h");
        System.out.flush();

        while (true) { // input (main) thread
            // if (hitResult == null ){ // game over
            if (hitResult.charAt(0)=='1'){ // game over
                    // System.out.println(clear);
                if (!clear){ // drawing thread not complete
                    continue;
                } else { // drawing thread complete; ending
                // System.out.println("breaking");
                    System.out.println("\n\033[32m-The "+ (currentPlayer != p1 ? "American" : "Japanese") +" navy was defeated by the general "+ otherPlayer.name +"!\033[0m");

                    System.out.flush();
                    break;
                    
                    // System.exit(0);
                }
            }
            
            int key = RawConsoleInput.read(true); // get the next character

            if (key == 3) {// exit
                System.out.println("\033[?1000l\033[?1006l\033[0m");
                break;
            }
            
            
            if (key == 27) { // ESC
                key = RawConsoleInput.read(true);
                // System.out.println("escaped");
                if (key == '[') {
                    key = RawConsoleInput.read(true);
                    if (key == '<') { // Mouse SGR Mode
                        int[] data      = new int[4];
                        int   dataIndex = 0;

                        while ((key = RawConsoleInput.read(true)) != -1 ) {
                            if        (key == 'm' || key == 'M') {
                                data[3] = (key == 'm') ? 1 : 0;
                                break;
                            } else if (key == ';'              ) {
                                dataIndex++;
                            } else                               {
                                data[dataIndex] = data[dataIndex] * 10 + (key - '0');
                            }
                        }
                        // System.out.println("Mouse Event: " + event.toString());
                        if (data[3] == 1) {
                            continue;
                        }
                        int x;
                        int y;
                        // System.out.println("\n"+data[1] + " " + data[2]);

                        if (sizeY>sizeX/2){ // vertical clicking
                            // offset the points to click
                            x = (data[1]+1)/2 - sizeX/2+3;
                            y = data[2] - (p1 == currentPlayer ?1:2) * (sizeY-1) / 3  + 4;
                        } else{ // horizontal clicking
                            // offset the points to click
                            x = (data[1]+1)/2 - sizeX * (p1 == currentPlayer?1:3)/4 + 3;
                            y = data[2] - sizeY/2 + 3;
                        }

                        // System.out.println(0 <= x && x <= 9 && 0 <= y && y <= 9);
                        if (0 <= x && x <= 9 && 0 <= y && y <= 9){
                            // System.out.println("click confirmed");
                            if (currentPlayer.target[1] ==x && currentPlayer.target[0]==y){ // double click to attack
                                hitResult = currentPlayer.hit(); // attack the player

                                // if (hitResult == null){ // current player loses
                                if (hitResult.charAt(0)=='1'){ // current player loses
                                        if (save!=null){ // save game end time
                                        try {
                                            save.writeByte(127);
                                            save.writeLong(System.currentTimeMillis()); // game end time
                                            save.writeByte(255);
                                        } catch (IOException e) {
                                            e.printStackTrace();
                                        }
                                    }
                                    
                                    System.out.print("\033[?1000l\033[?1006l\033[H\033[2J\033[32m");

                                    // ending message
                                    System.out.print(hitResult.substring(1)+"-The "+ (currentPlayer == p1 ?  "American" : "Japanese") +" navy was defeated by the general "+ currentPlayer.name +"!\n");

                                    renderingThread.interrupt(); // wait for the other to close
                                }

                                // switch players
                                Board temp = currentPlayer;
                                currentPlayer = otherPlayer;
                                otherPlayer = temp;
                            } else {
                                currentPlayer.target[1] = x;
                                currentPlayer.target[0] = y;
                            }
                            moved = true;
                        }

                    }
                }
            } else if (key == 'w' ) { //up
                currentPlayer.target[0] = Math.max(0, currentPlayer.target[0] - 1);
                moved = true;
            } else if (key == 's' ) { // down
                currentPlayer.target[0] = Math.min(9, currentPlayer.target[0] + 1);
                moved = true;
            } else if (key == 'a' ) { // left
                currentPlayer.target[1] = Math.max(0, currentPlayer.target[1] - 1);
                moved = true;
            } else if (key == 'd' ) { // right
                currentPlayer.target[1] = Math.min(9, currentPlayer.target[1] + 1);
                moved = true;
            } else if (key == '\n') { // shoot
                hitResult = currentPlayer.hit(); // attack the player

                // if (hitResult == null){ // current player loses
                if (hitResult.charAt(0)=='1'){ // current player loses
                        if (save!=null){ // save game end time
                        try {
                            save.writeByte(127);
                            save.writeLong(System.currentTimeMillis()); // game end time
                            save.writeByte(255);
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                    
                    System.out.print("\033[?1000l\033[?1006l\033[H\033[2J\033[32m");

                    // ending message
                    System.out.print(hitResult.substring(1)+"-The "+ (currentPlayer == p1 ? "American" : "Japanese") +" navy was defeated by the general "+ currentPlayer.name +"!\n");

                    renderingThread.interrupt(); // wait for the other to close
                }

                // switch players
                Board temp = currentPlayer;
                currentPlayer = otherPlayer;
                otherPlayer = temp;
            }
        }
    }

    public static void rollingPrint(String output, int delay) {
        int outputLength = output.length();
        for (int i = 0; i < outputLength; i++) {
            lineCount++;
            // System.out.print("\n"+output.indexOf(" ")+','+lineCount);
            if (lineCount+output.indexOf(" ")>sizeX*2){
                System.out.println();
                lineCount=0;
                // System.out.print("hit");

            }
            char out = output.charAt(0);
            output = output.substring(1);
            System.out.print(out);

            int time = delay;

            // if (out ==' ') time+=100;
            if (out == ','                            ) time += 100;
            if (out == '.' || out == '!' || out == '?') time += 400;
            try                              {
                Thread.sleep(time);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    public static void rollingPrint(String output) {
        rollingPrint(output, 50);
    }
}
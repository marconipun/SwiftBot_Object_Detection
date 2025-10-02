
import swiftbot.*;

import javax.imageio.ImageIO;
import java.util.concurrent.atomic.AtomicBoolean;
import java.awt.event.WindowAdapter;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Random;
import java.util.Scanner;

public class Detect_Object {

	static String mode = "";
	static boolean logwritten = false;

	static SwiftBotAPI swift_Bot; //Define the SwiftBot object

	public static void main(String[] args) throws InterruptedException{


		try {
			swift_Bot = new SwiftBotAPI();
		} catch (Exception e) {

			System.out.println("\nI2C disabled!"); // Connection error handled with an exception   
			System.out.println("Run the following command:");
			System.out.println("sudo raspi-config nonint do_i2c 0\n");
			System.exit(5);
		}

		//Main Menu and welcome message
		System.out.println("");
		System.out.println("*************************************************************************************");
		System.out.println("*************************************************************************************");
		System.out.println("\n\t\t\tWelcome to SwiftBot Detect Object\n");
		System.out.println("");
		System.out.println("    ____       __            __     ____  __      _           __ \r\n"
				+ "   / __ \\___  / /____  _____/ /_   / __ \\/ /_    (_)__  _____/ /_\r\n"
				+ "  / / / / _ \\/ __/ _ \\/ ___/ __/  / / / / __ \\  / / _ \\/ ___/ __/\r\n"
				+ " / /_/ /  __/ /_/  __/ /__/ /_   / /_/ / /_/ / / /  __/ /__/ /_  \r\n"
				+ "/_____/\\___/\\__/\\___/\\___/\\__/   \\____/_.___/_/ /\\___/\\___/\\__/  \r\n"
				+ "                                           /___/                 ");
		System.out.println("");
		System.out.println("**************************************************************************************");
		System.out.println("**************************************************************************************\n");

		System.out.println("Scan the QR code to select the mode...");
		System.out.println("");
		System.out.println("[1].Curious SwiftBot");
		System.out.println("[2].Scardey SwiftBot");
		System.out.println("[3].Dubious SwiftBot");
		System.out.println("[4].Fun SwiftBot");

		System.out.println("");
		System.out.print("Press the buttonX on the SwiftBot to terminate the program\n");

		//Terminate calling throughout the program
		terminateButton();

		//Calling the Qr CODE Scanner
		Qrcode();



	}

	public static void terminateButton() {
		try {
			swift_Bot.disableAllButtons(); // all buttons first disable

			swift_Bot.enableButton(Button.X, () -> { //enable x to terminate
				swift_Bot.fillButtonLights();
				swift_Bot.stopMove();
				swift_Bot.disableUnderlights();
				System.out.println("********** Button X Pressed: Program terminating.. **********\n"); 
				System.out.println("********** Do you want to view the execution log? **********\n");
				System.out.println("Press button Y for yes        Press button X for no\n");
				swift_Bot.disableButton(Button.X); // disable button after using it
				// prompting
				terminationPrompt();
			});

		} catch (Exception e) {
			System.out.println("ERROR occurred when setting up buttons.");
			e.printStackTrace();
			System.exit(5);
		}
	}
	//Prompt when termination
	private static void terminationPrompt() {
		AtomicBoolean wantToViewLog = new AtomicBoolean(false);

		swift_Bot.enableButton(Button.Y, () -> { //what will happen 
			wantToViewLog.set(true);
			swift_Bot.disableButton(Button.Y);
		});

		swift_Bot.enableButton(Button.X, () -> {
			wantToViewLog.set(false);
			swift_Bot.disableButton(Button.X);
		});

		try { 
			Thread.sleep(5000); // Wait 5 seconds for input
		} catch (InterruptedException e) {
			System.err.println("Error while waiting for button inputs");
			e.printStackTrace();
		}
		swift_Bot.disableAllButtons(); // Ensure all buttons are disabled

		long executionTime = System.currentTimeMillis();	
		int encounters = 0;

		try {
			writeLog(executionTime, encounters);
		} catch (Exception e) {
			e.printStackTrace();
		}
		//check what the boolean is
		if (wantToViewLog.get()) { //press y
			try {
				displayLog();
			} catch (IOException e) {
				e.printStackTrace();
			}
		} else {
			System.out.println("Log file saved at: /data/home/pi/logFiles"); //press x or not pressing anything
			System.out.println("Image saved at: /data/home/pi/images");
		}
		System.exit(0);
	}
	//Detect input 
	public static void Qrcode() {

		long startTime = System.currentTimeMillis(); //see the current time that is on the system
		long endTime = startTime + 10000; // 10 seconds in milliseconds
		System.out.println("");
		System.out.println("Starting 10s timer to scan a QR code");
		System.out.println("");
		try {
			while (System.currentTimeMillis() < endTime) { // set a timer to loop

				BufferedImage img = swift_Bot.getQRImage();
				String decodeSelection = swift_Bot.decodeQRImage(img);

				//check if the Input is Empty
				if(decodeSelection.trim().isEmpty()) {
					System.out.println("No QR code detected!!!! Try Again changing the distance from the camera");
					//check if the Input is Curious
				}else if(decodeSelection.equals("Curious")) {
					mode = "Curious SwiftBot";
					System.out.println("SUCCESS!!! : You selected " + decodeSelection + " Mode" );
					Thread.sleep(4000);
					curiousBot();
					break;
					//check if the Input is Scaredy
				}else if(decodeSelection.equals("Scaredy")) {
					mode = "Scaredy SwiftBot";
					System.out.println("SUCCESS!!! : You selected " + decodeSelection + " Mode" );
					Thread.sleep(4000);
					scaredyBot();
					break;
					//check if the Input is Dubious
				}else if(decodeSelection.equals("Dubious")) {
					mode = "Dubious SwiftBot";
					System.out.println("SUCCESS!!! : You selected " + decodeSelection + " Mode" );
					Thread.sleep(4000);
					dubiousBot();
					break;
				}else if(decodeSelection.equals("Fun")) {
					Thread.sleep(4000);
					funbot();

				}else {
					System.out.println("Invalid Input, try using another.");
				}
				System.out.println("");
				Thread.sleep(1000);
				System.out.println("");
			}

		}catch(Exception e) {
			System.out.println("ERROR: Unable to scan for code.");
			e.printStackTrace();
			System.exit(5);
		}

		System.exit(0);
	}

	//write the execution log
	public static void writeLog(long executionTime, int Encounters) throws IOException {
		try {
			File directory = new File("/data/home/pi/logFiles");
			if(!directory.exists()){//if not directory exists create a one 
				//create a directory
				directory.mkdirs();
			}

			String logFile = "/data/home/pi/logFiles/SwiftBot_Log_" +System.currentTimeMillis()+".txt"; //name the file with unique name
			FileWriter file = new FileWriter(logFile, true); //create log file
			BufferedWriter bw = new BufferedWriter(file);// write to it

			bw.write("1. Mode: " + mode + "\n");
			bw.write("2. The duration of execution: " + executionTime + "ms"+ "\n");
			bw.write("Number of times the SwiftBot encountered an Object: " + Encounters + "\n");
			bw.write("File path where the images are saved: " + logFile + "\n");

			bw.close();  

		}catch(Exception e) {
			System.out.println("Error writing log file.");
			e.printStackTrace();
		}

	}

	//Display the log file
	public static void displayLog() throws IOException {
		try {
			File directory = new File("/data/home/pi/logFiles");
			File[] files = directory.listFiles();

			if (files == null || files.length == 0) {
				System.out.println("No log files found."); //if nothing is written to the log file
				return;
			}

			// find the most recently edited log
			File latestLogFile = null;
			long latestModified = 0;

			for (File file : files) {
				if (file.isFile() && file.getName().startsWith("SwiftBot_Log_")) {
					if (file.lastModified() > latestModified) {
						latestModified = file.lastModified();
						latestLogFile = file;
					}
				}
			}

			if (latestLogFile == null) {
				System.out.println("No valid log files found.");
				return;
			}
			// read and print the latest log file
			System.out.println("Reading log file: " + latestLogFile.getName());
			FileReader fileReader = new FileReader(latestLogFile);
			BufferedReader br = new BufferedReader(fileReader);

			String line;
			while ((line = br.readLine()) != null) { //print the line by line 
				System.out.println(line);
			}

			br.close();
			fileReader.close();

		} catch (Exception e) {
			System.out.println("Error reading log file.");
			e.printStackTrace();
		}
	}

	// wandering method defined
	public static void wandering() {

		int [] blue = {0, 0, 255};

		swift_Bot.startMove(40, 40);
		swift_Bot.fillUnderlights(blue);

	}

	//Image capture and save it
	public static void captureImage() {
		try {
			//Directory where images will be saved
			File directory = new File("/data/home/pi/images");
			//if not directory exists create a one 
			if(!directory.exists()){
				//create a directory
				directory.mkdirs();
			}

			BufferedImage img =  swift_Bot.takeStill(ImageSize.SQUARE_720x720);
			String filename = "/data/home/pi/images/TestImage_" + System.currentTimeMillis() + ".jpg";
			File outputFile = new File(filename);
			ImageIO.write(img, "jpg", outputFile); // save as a jpg file
			System.out.println("Image saved: " + filename); 
		} catch (IOException e) {
			System.out.println("Error capturing and saving image");
			e.printStackTrace();
			System.exit(5);
		}
	}
	// blinking for curious 
	public static void blinking() throws InterruptedException {
		int[] green = {0, 255, 0};
		for (int i = 0; i < 5; i++) {
			swift_Bot.fillUnderlights(green); 
			Thread.sleep(200); // blink 
			swift_Bot.disableUnderlights(); 
			Thread.sleep(200); 
		}

	}
	public static double checkDistance() {  // check the distance
		double distance = swift_Bot.useUltrasound();

		return distance;
	}

	//curious Swiftbot mode
	public static void curiousBot() {
		long initialTime = System.currentTimeMillis();
		double bufferzone = 30, requiredgap = 0;
		int distanceTo = 0;
		int[] green = {0, 255, 0};
		int[] blue = {0, 0, 255};
		int errorObject = 0;
		int encounter = 0;
		boolean moved = false;  // whether the swiftbot moved

		distanceTo = (int) checkDistance(); //check the object initial distance from the object before move 
		System.out.println("Initial distance to object: " + distanceTo);

		if (distanceTo > 200) {
			swift_Bot.fillUnderlights(blue);
			wandering(); //wandering if no object is there within 2m
		}

		boolean running = true;

		while (running) {

			distanceTo = (int) checkDistance();
			System.out.println("Current distance: " + distanceTo);

			while (distanceTo > 100) {    // Check if distance to object is greater than 1m, start wandering
				distanceTo = (int) checkDistance();
				wandering();
			}

			while (distanceTo > 100) {  //if distance is greater than 1m do wandering

				distanceTo = (int) checkDistance();
				errorObject++;

				//if the no objects detected then keep wandering
				if (errorObject > 2) {
					break;
				}
			}

			//check the object is detected
			if (distanceTo < 50) {
				//Turn the greenlight
				swift_Bot.fillUnderlights(green);
				encounter++; // count the number of objects detected
			}

			//if the object is beyond the bufferzone
			if (distanceTo > bufferzone) {
				requiredgap = distanceTo - bufferzone;
				swift_Bot.fillUnderlights(green); 
				swift_Bot.move(100, 100, (int) requiredgap * 10);
				moved = true;  

			} 
			//if the object is withing the bufferzone 
			else if (distanceTo < bufferzone) {
				requiredgap = bufferzone - distanceTo;
				swift_Bot.fillUnderlights(green); 
				swift_Bot.move(-100, -100, (int) requiredgap * 10);
				moved = true; 
			}

			//if the object is placed in the bufferzone 
			if (distanceTo == bufferzone) {
				running = false; // break the main while loop to stop rechecking distance
				swift_Bot.stopMove();
				if (moved) {
					swift_Bot.disableUnderlights();  
				} else {
					try {
						//if no change in initial and current distance then blink the lights
						blinking(); 
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}
				//after every movement capture an image and save it 
				captureImage();  

				//wait for 5 seconds
				try {
					Thread.sleep(5000);
					System.out.println("Waiting 5 seconds");
				} catch (InterruptedException e) {
					e.printStackTrace();
				}

				int newDistance = (int) checkDistance();
				System.out.println("Distance after 5 seconds: " + newDistance);

				// if the distance has changed
				if (newDistance != bufferzone) {
					System.out.println("Object moved, adjusting position...");
					while (newDistance != bufferzone) {

						if (newDistance > bufferzone) {
							requiredgap = newDistance - bufferzone;
							swift_Bot.fillUnderlights(green);
							swift_Bot.move(50, 50, (int) requiredgap * 10);

						} else if(newDistance < bufferzone) {
							requiredgap = bufferzone - newDistance;
							swift_Bot.fillUnderlights(green);
							swift_Bot.move(-50, -50, (int) requiredgap * 10);
						}

						newDistance = (int) checkDistance();
					}

					//after a movement light off
					swift_Bot.disableUnderlights();
				} 
				//if the distance has not changed move into a slightly different direction
				else if(newDistance == bufferzone){
					//create an object
					Random random = new Random();

					//generate randoms between 0 and 100 for speed
					int leftWheel = random.nextInt(101);
					int rightWheel = random.nextInt(101);

					swift_Bot.move(leftWheel, rightWheel, 1500);
					//run curious mode again 
					curiousBot();
				}
			}
		}
		long endTime = System.currentTimeMillis();
		long executionTime = endTime - initialTime;

		try {
			writeLog(executionTime, encounter);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	//blinking for Scaredy
	public static void blinking2() throws InterruptedException {
		int[] red = {255, 0, 0};
		for (int i = 0; i < 5; i++) {
			swift_Bot.fillUnderlights(red); 
			Thread.sleep(200); 
			swift_Bot.disableUnderlights(); 
			Thread.sleep(200); 
		}

	}
	//Scaredy swiftbot mode
	public static void scaredyBot() {

		long initialTime = System.currentTimeMillis();
		int [] red = {255,0,0};
		int distance2 = 0;
		int noObject = 0; 
		int encountObject1 = 0;
		long wait = 5000; // 5s 
		long ObjectEncounterTime = System.currentTimeMillis(); 
		long timerStart = System.currentTimeMillis(); //5 seconds timer
		boolean objectFound = false;

		//try to detect object within 5 seconds
		while((System.currentTimeMillis() - timerStart) < wait) {
			wandering();
			distance2 = (int) checkDistance();
			System.out.println("Checking distance: " + distance2);

			//object found within 50cm and then break the while loop
			if(distance2 < 50) {
				objectFound = true;
				encountObject1++;
				break;
			}
		}
		
		//if an object is detected
		if(objectFound) {
			swift_Bot.stopMove();
			captureImage();
			try {
				blinking2();
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}

			swift_Bot.fillUnderlights(red);
			swift_Bot.move(-50, -50, 1200); //backup
			swift_Bot.move(60, -60, 1000); // turn to opposite direction
			swift_Bot.move(55, 55, 3000);

			//	scaredyBot();

			ObjectEncounterTime = System.currentTimeMillis(); //rest the timer

			
		
		}
		else{
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}

			Random random = new Random();
			int leftWheel = random.nextInt(101);
			int rightWheel = random.nextInt(101);
			swift_Bot.move(leftWheel, rightWheel, 1000);

			swift_Bot.startMove(40, 40);


			ObjectEncounterTime = System.currentTimeMillis();
		}

		long loopStartTime = System.currentTimeMillis();

		while((System.currentTimeMillis() - loopStartTime) < wait) {
			distance2 = (int) checkDistance();

			if(distance2 < 50) {
				swift_Bot.stopMove();
				captureImage();
				encountObject1++;

				try {
					blinking2();
				} catch (InterruptedException e) {
					e.printStackTrace();
				}

				swift_Bot.fillUnderlights(red);
				swift_Bot.move(-50, -50, 1200); //backup
				swift_Bot.move(60, -60, 1000); // turn to opposite direction
				swift_Bot.move(55, 55, 3000);//move away for 3seconds

				//	scaredyBot();

				ObjectEncounterTime  = System.currentTimeMillis();

				objectFound = false;
			}

			else if((System.currentTimeMillis() - ObjectEncounterTime) > wait) {

				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}

				Random random = new Random();
				int leftWheel = random.nextInt(101);
				int rightWheel = random.nextInt(101);
				swift_Bot.move(leftWheel, rightWheel, 1000);		

				swift_Bot.startMove(40, 40);

				ObjectEncounterTime = System.currentTimeMillis();

			}

		}

		long totalTime = System.currentTimeMillis() - initialTime;  
		System.out.println("ScaredyBot execution time: " + totalTime + " milliseconds");

		try {
			writeLog(totalTime, encountObject1);
		} catch (IOException e) {

			e.printStackTrace();

		}

	}

	public static void dubiousBot() {

		Random random = new Random();
		int num = random.nextInt(2);

		if(num == 0) {
			System.out.println("Randomly chose: Curious SwiftBot");
			curiousBot();
		}else {
			System.out.println("Randomly chose: Scaredy SwiftBot");
			scaredyBot();
		}

	}

	public static void funbot() {
		Scanner scanner = new Scanner(System.in);
		int [] yellow = {255,255,0};
		swift_Bot.fillUnderlights(yellow);

		System.out.println("===========================================");
		System.out.println("      _____         _______             ");
		System.out.println("     /     \\       /       \\           ");
		System.out.println("    |  |  | |_____|  funBot  |           ");
		System.out.println("    |  |  | |     |      |          ");
		System.out.println("    |__|__|_|     |_________|           ");
		System.out.println("===========================================");

		System.out.println("Welcome to funBot mode");
		System.out.println("-------------------------------------------");
		System.out.println("Control your bot with these keys using keyboard:");
		System.out.println(" w = forward");
		System.out.println(" a = left");
		System.out.println(" s = backward");
		System.out.println(" d = right");
		System.out.println("-------------------------------------------");
		System.out.println("Press Enter to confirm your choice");
		System.out.println("Press 'x' on ur keyboard to exit");
		System.out.println("===========================================");
		try {
			while(true) {
				char movement = scanner.next().charAt(0);

				switch (movement) {
				case 'w':  //  forward
					swift_Bot.move(100, 100, 800);
					break;
				case 'a':  // turn left
					swift_Bot.move(50, 10, 1000);
					break;
				case 's':  // backward
					swift_Bot.move(-60, -60, 1000);
					break;
				case 'd':  // turn right
					swift_Bot.move(10, 50, 1000);
					break;
				case 'x':
					System.exit(0);
				default:
					System.out.println("Invalid input! Please enter w, a, s, or d.");
					break;
				}
			}
		}catch (Exception e) {
			e.printStackTrace();
			System.out.println("Error in fun bot");
		}
	}
}






















/*
 *		Interpreter for the notorious Brainfuck language 
 *				(https://en.wikipedia.org/wiki/Brainfuck)
 *		Takes in either command line input or an input file
 *		Treats the input as BF code and simulates a tape as appropriate
 *
 *		Eden Carrier 2021
 *
*/
import java.util.HashMap;
import java.util.Scanner;

import java.io.BufferedReader;
import java.io.FileReader;

public class BFInterpreter{
	
	/*
		Basic data type, representing a cell on the tape
		Avoids having to handle bounds checking elsewhere
	*/
	private static class Byte{
		private int value;
		
		public Byte(){
			value = 0;
		}
		
		public void inc(){
			if( value == 255 ){
				value == 0;
			}else{
				value++;
			}
		}
		
		public void dec(){
			if( value == 0 ){
				value == 255;
			}else{
				value--;
			}
		}
		
		public int read(){
			return value;
		}
		
		public void write( int val ){
			value = val;
		}
		
		public void print(){
			System.out.print( (char)value );
		}
		
		public String toString(){
			String o = "" + value;
			return o;
		}
	}
	
	private static final String CHARSET = "[]<>+-.,";
	// debug flag. when set, the tape is dumped to system.out at the end of execution
	private static final int TAPE_MODE = 0;
	
	private static ArrayList<Byte> tape;
	private static String program;
	
	// used for pairing off brackets
	private static HashMap<Integer,Integer> bracketsLtR;
	private static HashMap<Integer,Integer> bracketsRtL;
	
	// the tape pointer
	private static int tp;
	
	// confirm program valid before beginning execution
	public static void syntaxchecking( String rawinput ){
		// remove comments
		program = ""
		for( int i = 0; i < rawinput.length(); i++ ){
			if( CHARSET.indexOf( rawinput.charAt(i) ) != -1 ){
				program += rawinput.charAt(i);
			}
		}
		// check for paired brackets
		// two rules are sufficient for validity:
		// 		1 - the total number of left and right must be equal
		//		2 - as you walk through the program, you must always have seen at least as many left as right
		int ls = 0;
		int rs = 0;
		for( int i = 0; i < program.length(); i++ ){
			if( program.charAt(i) == '[' ){
				ls++;
			}else if( program.charAt(i) == ']' ){
				rs++;
			}
			if( ls < rs ){
				System.out.println( "SYNTAX ERROR: incorrectly paired brackets. Compilation failed." );
				System.exit(1);
			}
		}
		if( ls != rs ){
			System.out.println( "SYNTAX ERROR: incorrectly paired brackets. Compilation failed." );
			System.exit(2);
		}
		// aaaand youre done. Brainfuck doesn't really have many syntax rules
		// one last thing, add an EOF char
		program += "#";
	}
	
	// utility to determine which brackets go with which
	// prereq: brackets confirmed to be valid already
	public static void pairBrackets(){
		bracketsLtR = new HashMap<>();
		bracketsRtL = new HashMap<>();
		boolean done = false;
		String programcopy = program.clone();
		while(!done){
			done = true;
			int lastleft = -1;
			for( int i = 0; i < programcopy.length(); i++ ){
				if( programcopy.charAt(i) != '[' && programcopy.charAt(i) != ']' )
					continue;
				done = false;
				if( programcopy.charAt(i) != '[' ){
					lastleft = i;
				}else{
					if( lastleft != -1 ){
						bracketsLtR.put( lastleft, i );
						bracketsRtL.put( i, lastleft );
						programcopy = programcopy.substring(0,lastleft) + "*" + programcopy.substring(lastleft+1) + "*" + programcopy.substring(i+1);
						lastleft = -1;
					}
				}
			}
		}
	}
	
	// the tape in BF is nominally infinite. in practice I just extend it if you'd reach the end
	public static void extendTape(){
		for( int i = 0; i < 64; i++ ){
			tape.add( new Byte() );
		}
	}
	
	// the actual main function. once preprocessing is handled, steps through the program and executes it
	// prereq: validity checked and brackets paired off
	public static void interpret(){
		int pc = 0;
		tp = 0;
		Scanner looky = new Scanner(System.in);
		while( program.charAt(pc) != '#' ){		// EOF character, added in syntaxchecking()
			char c = program.charAt(pc);
			if( c == '[' ){
				if( tape.get( tp ).read() == 0 ){
					tp = bracketsLtR.get( tp );
				}
			}else if( c == ']' ){
				if( tape.get( tp ).read() != 0 ){
					tp = bracketsRtL.get( tp );
				}
			}else if( c == '<' ){
				tp--;
				if( tp < 0 ){	// some BF interpreters make the tape infinite in both directions. I did not
					System.out.println( "Runtime error: attempted to go past 0 on tape." );
					System.exit(4);
				}
			}else if( c == '>' ){
				tp++;
				if( tp = tape.size() ){
					extendTape();
				}
			}else if{ c == '+' ){
				tape.get( tp ).inc();
			}else if( c == '-' ){
				tape.get( tp ).dec();
			}else if( c == '.' ){
				tape.get( tp ).print();
			}else if( c == ',' ){
				tape.get( tp ).write( Integer.parseInt(looky.next()) );
			}else{
				System.out.println("uh oh");
				System.exit(3);
			}
			pc++;
		}
	}
	
	// debug helper that prints the whole tape, with the tp marked
	public static void dumpTape(){
		System.out.println( "Tape State:" );
		for( int i = 0; i < tape.size(); i++ ){
			if( i == tp )
				System.out.print( ">" );
			System.out.print( tape.get(i) );
			if( i == tp )
				System.out.print( "<" );
			System.out.print( " " );
		}
		System.out.println();
	}
	
	// file read function for file input option
	public static void fileIn( String filename ){
		BufferedReader infile = null;
		String file = "";
		try{
			infile = new BufferedReader( new FileReader( filename ) );
			String line = infile.readLine();
			while( line != null ){
				file += line;
				line = infile.readLine();
			}
		}catch( Exception e ){
			System.out.println( "error reading file" );
			System.exit(9);
		}
		syntaxchecking( file );
	}
	
	// system.in read function for commmand line input option
	public static void lineIn(){
		System.out.println( "Enter program. To terminate, enter a line starting with '#'." );
		String file = ""
		Scanner looky = new Scanner(System.in);
		String line = looky.nextLine();
		while( line.charAt(0) != '#' ){
			file += line;
			line = looky.nextLine();
		}
		syntaxchecking( file );
	}
	
	// main
	// takes one or two arguments
	// first argument determines which input mode to used
	// if it is 'true' (or really anything starting with 't') then command line is used
	// if it is anything else, file input is used, and a second argument must specify the input filename
	public static void main(String[]args){
		if( args.length > 2 ){
			System.out.println( "java BFInterpreter isFile [filename]" );
			System.exit(0);
		}
		if( args[0].charAt(0) != 't' && args[0].charAt(0) != 'T' ){
			lineIn();
		}else{
			fileIn( args[1] );
		}
		pairBrackets();
		tape = new ArrayList<>();
		extendTape();
		interpret();
		if( TAPE_MODE == 1 ){
			dumpTape();
		}
	}
}




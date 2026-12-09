package dev.blunt.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "dead")
public class DeadCommand implements Runnable{

    @Option(names = {"-id", "--id"}, required = true)
    String id;

    @Override
    public void run(){
        
    }
}

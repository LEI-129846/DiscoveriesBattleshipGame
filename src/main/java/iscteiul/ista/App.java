package iscteiul.ista;

import iscteiul.ista.battleship.Tasks;

public class App {
    public static void main(String[] args) {
        if (args.length > 0 && "--cli".equals(args[0])) {
            Tasks.taskB();
            return;
        }
        WebServer.start();
    }
}

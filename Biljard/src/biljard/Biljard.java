/*

gör så att man inte kan placera bollarna i hål
gör eventuellt så att en boll försvinner när den hamnar i ett hål

*/


package biljard;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import java.util.Random;

public class Biljard{  

    final static int UPDATE_FREQUENCY = 100;    // Global constant: fps, ie times per second to simulate
    final static JFrame frame = new JFrame("Billiard");

    public static void main(String[] args) {
        
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        startGame();
    }
    
    public static void startGame(){
        
        Table newTable = new Table();
        ScoreBoard scoreBoard = new ScoreBoard(newTable);
        scoreBoard.setLayout(new GridLayout(2,2));
        newTable.addScoreBoard(scoreBoard);

        frame.add(newTable, BorderLayout.SOUTH); 
        frame.add(scoreBoard, BorderLayout.NORTH);
        frame.pack();
        frame.setVisible(true);
    }
}

/**
 * ****************************************************************************************
 * Table
 *
 * The table has some constants and instance variables relating to the graphics and
 * the balls. When simulating the balls it starts a timer
 * which fires UPDATE_FREQUENCY times per second. Each time the timer is
 * activated one step of the simulation is performed. The table reacts to
 * events to accomplish repaints and to stop or start the timer.
 *
 */

class ScoreBoard extends JPanel{
    
    Table myTable;
    private final int BOARD_WIDTH; 
    private final int BOARD_HEIGHT = 100;
    private final int BORDER_THICKNESS;
    private final Color BOARD_COLOR    = new Color(255,255, 255);
    private final Color BORDER_COLOR    = Color.black;
    
    ScoreBoard(Table table){
        myTable = table;
        BOARD_WIDTH = myTable.TABLE_WIDTH;
        BORDER_THICKNESS = myTable.WALL_THICKNESS;
        setPreferredSize (new Dimension(BOARD_WIDTH, BOARD_HEIGHT));
    }
    
    public void paintComponent(Graphics g){
        g.setColor(BORDER_COLOR);
        g.fillRect(0, 0, BOARD_WIDTH + 2 * BORDER_THICKNESS, BOARD_HEIGHT + 2 * BORDER_THICKNESS);
        g.setColor(BOARD_COLOR);
        g.fillRect(BORDER_THICKNESS, BORDER_THICKNESS, BOARD_WIDTH, BOARD_HEIGHT);
        g.setColor(Color.black);
        g.setFont(new Font("default", Font.BOLD, 16));
        g.drawString("Player 1: " + myTable.player1.stringScore() + " points", 50, 50);
        g.drawString("Player 2: " + myTable.player2.stringScore() + " points", 50, 70);
        g.drawString("Player " + myTable.activePlayer + "'s turn", 210,50);
    }
    
    void updateScoreBoard(){
        repaint();
    }
}

class Player{ //behöver det här verkligen vara en egen klass?
    int score = 0;
    boolean isYourTurn;
    
    Player(Boolean initialTurn){
        isYourTurn = initialTurn;
    }
    
    void changeTurn(){
        isYourTurn = !isYourTurn;
    }
    
    String stringScore(){
        String s = Integer.toString(score);
        return s;
    }
}

class Table extends JPanel implements MouseListener, MouseMotionListener, ActionListener {

    final int   TABLE_WIDTH    = 400;
    final int   TABLE_HEIGHT   = 600;
    final int   WALL_THICKNESS = 20;
    final int UPPER_WALL_THICKNESS = 40;
    private final Color COLOR          = new Color(0,94,176);
    private final Color WALL_COLOR     = Color.black;
    final Timer simulationTimer;
    final int NUMBER_OF_BALLS = 8;
    ScoreBoard scoreBoard;
    Ball[] balls = new Ball[NUMBER_OF_BALLS];
    CueBall cueBall;
    Hole[] holes = new Hole[4];
    Player player1;
    Player player2;
    int activePlayer; //är det här en bra lösning?
    private final JButton button;
    private String winner = "";
    final int winScore = 3;
    Boolean gameFinished = false;
    
    Table() {
        
        setPreferredSize(new Dimension(TABLE_WIDTH + 2 * WALL_THICKNESS,
                                       TABLE_HEIGHT + 2 * WALL_THICKNESS));
        
        createHoles();
        createCueBall();
        createInitialBalls();
        player1 = new Player(true);
        player2 = new Player(false);
        activePlayer = 1; 
        
        button = new JButton("New game");
        this.add(button);
        button.addActionListener(this);
        
        addMouseListener(this);
        addMouseMotionListener(this);

        simulationTimer = new Timer((int) (1000.0 / Biljard.UPDATE_FREQUENCY), this);
    }

    void addScoreBoard(ScoreBoard board){
        scoreBoard = board;
    }
    
    private void createInitialBalls(){
        Random random = new Random();

        for(int i=1; i<NUMBER_OF_BALLS; i++){ 
            
            int maxPosX = TABLE_WIDTH + WALL_THICKNESS - Ball.RADIUS;
            int minPosX = WALL_THICKNESS + Ball.RADIUS;
            int maxPosY = WALL_THICKNESS + TABLE_HEIGHT - Ball.RADIUS;
            int minPosY = WALL_THICKNESS + Ball.RADIUS;

            int xPos = (int) (random.nextInt(maxPosX-minPosX) + minPosX);
            int yPos = (int) (random.nextInt(maxPosY-minPosY) + minPosY);
            Coord initialPosition = new Coord(xPos,yPos); 
            
            while(!uniquePosition(initialPosition,i) || nearHole(initialPosition)){
                xPos = (int) (random.nextInt(maxPosX-minPosX) + minPosX);
                yPos = (int) (random.nextInt(maxPosY-minPosY) + minPosY);
                initialPosition = new Coord(xPos,yPos);                
            }

            Ball ball = new Ball(initialPosition, this);
            balls[i] = ball;
        }
    }
    
    private void createCueBall(){
        int x = TABLE_WIDTH/2+Ball.RADIUS;
        int y = 100;
        final Coord initialPosition = new Coord(x,y);
        cueBall = new CueBall(initialPosition,this);
        balls[0] = cueBall;        
    }
    
    private boolean uniquePosition(Coord pos, int index){
        for(int i=0; i<index;i++){
            if(Coord.distance(pos, balls[i].position) <= Ball.RADIUS*2 && !balls[i].isBeingPlaced){
                return false;
            }
        }
        return true;
    }
    
    private boolean nearHole(Coord pos){
        boolean isNear = false;
        for(Hole hole:holes){
            if(Coord.distance(hole.position, pos) < Ball.RADIUS + Hole.RADIUS){
                isNear = true;
            }      
        }
        return isNear;
    }
    
    private void createHoles(){ //korta ner funktionen
        
        int xul = WALL_THICKNESS + Hole.RADIUS;
        int yul = WALL_THICKNESS + Hole.RADIUS;
        int xur = TABLE_WIDTH + WALL_THICKNESS - Hole.RADIUS;
        int yur = WALL_THICKNESS + Hole.RADIUS;
        int xll = WALL_THICKNESS + Hole.RADIUS;
        int yll = WALL_THICKNESS + TABLE_HEIGHT - Hole.RADIUS;
        int xlr = TABLE_WIDTH + WALL_THICKNESS - Hole.RADIUS;
        int ylr = WALL_THICKNESS + TABLE_HEIGHT - Hole.RADIUS;
       
        final Coord upperLeftPos = new Coord(xul,yul);
        final Coord upperRightPos = new Coord(xur, yur);
        final Coord lowerLeftPos = new Coord(xll, yll);
        final Coord lowerRightPos = new Coord(xlr, ylr);
       
        Hole upperLeftHole = new Hole(upperLeftPos);
        Hole upperRightHole = new Hole(upperRightPos);
        Hole lowerLeftHole = new Hole(lowerLeftPos);
        Hole lowerRightHole = new Hole(lowerRightPos);
        
        holes[0] = upperLeftHole;
        holes[1] = upperRightHole;
        holes[2] = lowerLeftHole;
        holes[3] = lowerRightHole;
    }
    
    public void changeTurns(){ 
        player1.changeTurn();
        player2.changeTurn();
        
        if(activePlayer == 1){
            activePlayer = 2;
        }
        else{
            activePlayer = 1;
        }       
        scoreBoard.updateScoreBoard();
    }
    
    public void updateScore(Boolean isCueBall){ //ska den vara här? inte i typ main?
        if(isCueBall){
            if(player1.isYourTurn && player1.score != 0){
                player1.score--;
            }
            else if (player2.isYourTurn && player2.score != 0){
                player2.score--;
            }           
        }
        else{
            if(player1.isYourTurn){
                player1.score++;
            }
            else{
                player2.score++;
            }
        }
    }
    
    public void assessGame(){
        if(player1.score == winScore){
            winner = "player1";
        }
        else if(player2.score == winScore){
            winner = "player2";
        }
        gameFinished = true;
    }
    
    public void actionPerformed(ActionEvent e) { // Timer event. rörig funktion, dela upp i flera funktioner?
        if(e.getSource() == simulationTimer){
            boolean ballsNotMoving = true;
            for(Ball ball: balls){
                ball.move(balls, holes);
                if (ball.isMoving()) {
                    ballsNotMoving = false;               
                }   
            }
            repaint();
            if(ballsNotMoving){
                boolean inHole = false;
                for(Ball ball:balls){
                    if(ball.inHole(holes)){
                        inHole = true;   
                    }
                }
                if(!inHole){
                    changeTurns();

                }
                simulationTimer.stop();  
            }
        }
        else if (e.getSource() == button){
            simulationTimer.stop();
            Biljard.frame.remove(this);
            Biljard.startGame();
        }
    }

    public void mousePressed(MouseEvent e) {  
        Coord mousePosition = new Coord(e);
        cueBall.setAimPosition(mousePosition);  //  To show aiming line
    }

    public void mouseReleased(MouseEvent e) {
        cueBall.shoot();
    }

    public void mouseDragged(MouseEvent event) {
        Coord mousePosition = new Coord(event);
        cueBall.updateAimPosition(mousePosition);
        repaint();
    }

    // Obligatory empty listener methods
    public void mouseClicked(MouseEvent e) { //dela upp i flera funktioner?
        Coord mousePosition = new Coord(e);
        
        int maxPosX = TABLE_WIDTH + WALL_THICKNESS - Ball.RADIUS;
        int minPosX = WALL_THICKNESS + Ball.RADIUS;
        int maxPosY = WALL_THICKNESS + TABLE_HEIGHT - Ball.RADIUS;
        int minPosY = WALL_THICKNESS + Ball.RADIUS;
        
        for(int i=0; i<balls.length;i++){
            if(balls[i].isBeingPlaced && uniquePosition(mousePosition, balls.length) 
                                      && mousePosition.x >= minPosX && mousePosition.x <= maxPosX 
                                      && mousePosition.y >= minPosY && mousePosition.y <= maxPosY
                                      && !nearHole(new Coord(mousePosition.x, mousePosition.y))){
                balls[i].placeBall(e.getX(),e.getY(),i);
            }
        } 
    }
    public void mouseEntered(MouseEvent e) {}
    public void mouseExited(MouseEvent e) {}
    
    public void mouseMoved(MouseEvent e){
        int x = e.getX();
        int y = e.getY();
        Coord pos = new Coord(x,y);
        for(int i=0; i<balls.length;i++){
            if(balls[i].isBeingPlaced){
                balls[i].position.x = e.getX();
                balls[i].position.y = e.getY();
                repaint();
            }
        } 
    }
    
    public void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g2D = (Graphics2D) graphics;
        g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, // This makes the graphics smoother
                RenderingHints.VALUE_ANTIALIAS_ON);

        g2D.setColor(WALL_COLOR);
        g2D.fillRect(0, 0, TABLE_WIDTH + 2 * WALL_THICKNESS, TABLE_HEIGHT + 2 * WALL_THICKNESS);

        g2D.setColor(COLOR);
        g2D.fillRect(WALL_THICKNESS, WALL_THICKNESS, TABLE_WIDTH, TABLE_HEIGHT);

        for(Hole hole:holes){
            hole.paint(g2D);
        }
        
        for(Ball ball:balls){
            ball.paint(g2D);
        }
                
        balls[0].paint(g2D);
        
        graphics.setColor(Color.black);
        graphics.setFont(new Font("default", Font.BOLD, 40));
        
        if(winner.equals("player1")){
            graphics.drawString("Player 1 won!", 100, TABLE_HEIGHT/2 + 10);
        }      
        else if(winner.equals("player2")){
            graphics.drawString("Player 2 won!", 100, TABLE_HEIGHT/2 + 10);
        }
    }
}  // end class Table

/**
 * ****************************************************************************************
 * Ball:
 *
 * The ball has instance variables relating to its graphics and game state:
 * position, velocity, and the position from which a shot is aimed (if any).
 * 
 */
class Ball {

    Color  COLOR               = new Color(143, 1, 0);
    private final int    BORDER_THICKNESS    = 2;
    static int RADIUS              = 15;
    private final double DIAMETER            = 2 * RADIUS;
    private final double FRICTION            = 0.010;                          // its friction constant (normed for 100 updates/second)
    private final double FRICTION_PER_UPDATE =                                 // friction applied each simulation step
                          1.0 - Math.pow(1.0 - FRICTION,                       // don't ask - I no longer remember how I got to this
                                         100.0 / Biljard.UPDATE_FREQUENCY);           
    Coord position;
    Coord velocity;
    Table myTable;
    private double[] lastDistance;
    boolean isBeingPlaced;

    Ball(Coord initialPosition, Table table) {
        myTable = table;
        position = initialPosition;
        lastDistance = new double[myTable.NUMBER_OF_BALLS];
        velocity = new Coord(0.0001,0.0001);  // WARNING! Are initial velocities 
    }                                         // clones or aliases? Is this important?
    
    boolean isMoving() {    // if moving too slow I am deemed to have stopped
        return velocity.magnitude() > FRICTION_PER_UPDATE;
    }
    
    void move(Ball[] balls, Hole[] holes) {
        if (inHole(holes) && !isBeingPlaced){
            fallInHole();
        }
        if (hitLeftOrRightWall()) {
            changeHorizontalDirection();
        }
        else if (hitUpperOrLowerWall()){
            changeVerticalDirection();
        }
        for(int i=0; i<balls.length; i++){
            if (balls[i] != this && collision(balls[i],i)){ 
                effectsOfCollision(balls[i]);
            }
            lastDistance[i] = Coord.distance(balls[i].position, this.position);
        }
        if(isMoving()){
            position.increase(velocity);      
            velocity.decrease(Coord.mul(FRICTION_PER_UPDATE, velocity.norm()));            
        }

    }
    
    boolean inHole(Hole[] holes){
        boolean isInHole = false;
        for(Hole hole:holes){
            if(Coord.distance(this.position, hole.position) < (Hole.RADIUS)){
               isInHole = true; 
            }
        }
        return isInHole;
    }
    
    void fallInHole() {  
        velocity = new Coord(0,0);
        myTable.updateScore(false);
        myTable.scoreBoard.updateScoreBoard();
        myTable.assessGame();
        isBeingPlaced = true;
    }
    
    void placeBall(int x, int y, int index){
        position.x = x;
        position.y = y;
        isBeingPlaced = false;    
        myTable.changeTurns();  
    }
    
    boolean hitLeftOrRightWall(){
       return ((velocity.x > 0 && position.x + RADIUS >= myTable.TABLE_WIDTH + myTable.WALL_THICKNESS) 
            || (velocity.x < 0 && position.x - RADIUS <= myTable.WALL_THICKNESS));
    }
    
    boolean hitUpperOrLowerWall(){
        return ((velocity.y < 0 && position.y - RADIUS <= myTable.WALL_THICKNESS) 
            || (velocity.y > 0 && position.y + RADIUS >= myTable.TABLE_HEIGHT + myTable.WALL_THICKNESS));
    }
    
    void changeVerticalDirection(){
        velocity.y = -1*velocity.y;
    }
    
    void changeHorizontalDirection(){
        velocity.x = -1*velocity.x;
    }
    
    boolean collision(Ball otherBall, int index){
        return (Coord.distance(this.position, otherBall.position) < lastDistance[index] 
                && Coord.distance(this.position, otherBall.position) <= RADIUS*2);
    }
    
    void effectsOfCollision(Ball otherBall){
        double dx = (this.position.x - otherBall.position.x)/Coord.distance(this.position, otherBall.position);
        double dy = (this.position.y - otherBall.position.y)/Coord.distance(this.position, otherBall.position);
        Coord d = new Coord(dx, dy);
        double j = (Coord.scal(otherBall.velocity,d)-Coord.scal(this.velocity,d));
        this.velocity = Coord.add(this.velocity, Coord.mul(j,d));
        otherBall.velocity = Coord.sub(otherBall.velocity, Coord.mul(j,d));
    }
    // paint: to draw the ball, first draw a black ball
    // and then a smaller ball of proper color inside
    // this gives a nice thick border
    void paint(Graphics2D g2D) {
        g2D.setColor(Color.black);
        g2D.fillOval(
                (int) (position.x - RADIUS + 0.5),
                (int) (position.y - RADIUS + 0.5),
                (int) DIAMETER,
                (int) DIAMETER);
        g2D.setColor(COLOR);
        g2D.fillOval(
                (int) (position.x - RADIUS + 0.5 + BORDER_THICKNESS),
                (int) (position.y - RADIUS + 0.5 + BORDER_THICKNESS),
                (int) (DIAMETER - 2 * BORDER_THICKNESS),
                (int) (DIAMETER - 2 * BORDER_THICKNESS));
    }
    

} // end  class Ball  

class CueBall extends Ball{
    
    private Coord aimPosition;  // if aiming for a shot, ow null
    
    CueBall(Coord initialPosition, Table table) {
        super(initialPosition, table);
        COLOR = Color.white;
    }
    
    @Override
    void fallInHole() {  //det blir kodcuplicering men jaja
        velocity = new Coord(0,0);
        myTable.updateScore(true);
        myTable.scoreBoard.updateScoreBoard();
        isBeingPlaced = true;
    }
    
    private void paintAimingLine(Graphics2D graph2D) {
            Coord.paintLine(
                    graph2D,
                    aimPosition, 
                    Coord.sub(Coord.mul(2, position), aimPosition)
                           );
    }     
    
    @Override
    void paint(Graphics2D g2d){
        super.paint(g2d);
        if (isAiming()) {
            paintAimingLine(g2d);
        }
    }
    
    void setAimPosition(Coord grabPosition) {
        if (Coord.distance(position, grabPosition) <= RADIUS && !isMoving() && !isBeingPlaced && !myTable.gameFinished) {
            aimPosition = grabPosition;
        }
    }
    
    void updateAimPosition(Coord newPosition) {
        if (isAiming() && !isMoving() && !isBeingPlaced &&!myTable.gameFinished){
            aimPosition = newPosition;
        }
    }
    
    void shoot() {
        if (isAiming() && !isMoving() && !isBeingPlaced) {
            Coord aimingVector = Coord.sub(position, aimPosition);
            velocity = Coord.mul(Math.sqrt(15.0 * aimingVector.magnitude() / Biljard.UPDATE_FREQUENCY),
                                 aimingVector.norm());  // don't ask - determined by experimentation
            aimPosition = null;
            if (!myTable.simulationTimer.isRunning()) {
                myTable.simulationTimer.start();      
            }
        }
    }
    
    private boolean isAiming() {
        return aimPosition != null;
    }
}

class Hole {
    
    static int RADIUS = 20;
    Coord position;
    
    Hole(Coord pos){
        position = pos;
    }
    
    void paint(Graphics2D g2D) {
        g2D.setColor(Color.black);
        g2D.fillOval(
                (int) (position.x - RADIUS),
                (int) (position.y - RADIUS),
                (int) RADIUS*2,
                (int) RADIUS*2);
    }
}

/**
 * *****************************************************************************************
 * Coord
 *
 * A coordinate is a pair (x,y) of doubles. Also used to represent vectors. Here
 * are various utility methods to compute with vectors.
 *
 *
 */
class Coord {

    double x, y;

    Coord(double xCoord, double yCoord) {
        x = xCoord;
        y = yCoord;
    }
    
    Coord(MouseEvent event) {                   // Create a Coord from a mouse event
        x = event.getX();
        y = event.getY();
    }

    static final Coord ZERO = new Coord(0,0);
    
    double magnitude() {                        
        return Math.sqrt(x * x + y * y);
    }

    Coord norm() {                              // norm: a normalised vector at the same direction
        return new Coord(x / magnitude(), y / magnitude());
    }

    void increase(Coord c) {           
        x += c.x;
        y += c.y;
    }
    
    void decrease(Coord c) {
        x -= c.x;
        y -= c.y;
    }
    
    static double scal(Coord a, Coord b) {      // scalar product
        return a.x * b.x + a.y * b.y;
    } 
    
    static Coord sub(Coord a, Coord b) {        
        return new Coord(a.x - b.x, a.y - b.y);
    }
    
    static Coord add(Coord a, Coord b) {
        return new Coord(a.x + b.x, a.y + b.y);
    }

    static Coord mul(double k, Coord c) {       // multiplication by a constant
        return new Coord(k * c.x, k * c.y);
    }

    static double distance(Coord a, Coord b) {
        return Coord.sub(a, b).magnitude();
    }
    
    static void paintLine(Graphics2D graph2D, Coord a, Coord b){  // paint line between points
        graph2D.setColor(Color.black);
        graph2D.drawLine((int)a.x, (int)a.y, (int)b.x, (int)b.y);
    }
}
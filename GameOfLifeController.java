package com.example.demo;

import com.hazelcast.core.Hazelcast;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.core.IExecutorService;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.concurrent.*;

import javafx.animation.AnimationTimer;


public class GameOfLifeController {
    @FXML
    private Canvas canvas;
    @FXML
    private StackPane canvasContainer;
    @FXML
    private Label zoomLabel;
    @FXML
    private Label generations;
    @FXML
    private Button startButton;
    @FXML
    private ChoiceBox<String> algorithmChoiceBox;
    @FXML
    private TextField maxTurTextField;
    @FXML
    private Button resetButton;
    private int[][] pixels;
    int rows;
    int columns;
    private int [][]temp;
    private double zoom = 1.0;
    private final double baseCellSize = 20.0;
    private int generationsNumber=0;
    public String filename="Coral1000x1000.txt";
    private AnimationTimer timer;
    private int czas = 0;
    int x,y=0;
    int xpx,ypx;
    private int R = 1;//by to działało trzeba poprawić algorytm wstawiający na początku temp[][] odpowiednią ilość powłok z 0(początek iter()), bo inaczej out of bounds
    int maxTur=0;
    int processorThreads = Runtime.getRuntime().availableProcessors();
    private ExecutorService executor;
    private ExecutorService coordinatorExecutor;
    private boolean calculating = false;
    //int idk=0;
    long start, end;
    private HazelcastInstance hz;
    private IExecutorService distExecutor;
    @FXML
    public void initialize() {
        System.out.println("Available processors: "+processorThreads);
        pixels = loadPixels(filename);
        rows = pixels.length;
        columns = pixels[0].length;
        temp= new int[rows][columns];
        canvas.widthProperty().bind(
                canvasContainer.widthProperty()
        );
        canvas.heightProperty().bind(
                canvasContainer.heightProperty()
        );

        canvas.widthProperty().addListener(
                (obs, oldValue, newValue) -> drawPixels()
        );

        canvas.heightProperty().addListener(
                (obs, oldValue, newValue) -> drawPixels()
        );

        canvas.addEventHandler(
                ScrollEvent.SCROLL,
                event -> {
                    if (event.getDeltaY() > 0) {
                        zoom *= 1.1;
                    } else {
                        zoom /= 1.1;
                    }

                    zoom = Math.max(0.1, Math.min(zoom, 20.0));

                    updateZoomLabel();
                    drawPixels();
                    event.consume();
                }
        );

        updateZoomLabel();
        drawPixels();
    }
    @FXML
    private void zoomIn() {
        zoom = Math.min(zoom * 1.2, 20.0);
        updateZoomLabel();
        drawPixels();
    }
    @FXML
    private void zoomOut() {
        zoom = Math.max(zoom / 1.2, 0.01);
        updateZoomLabel();
        drawPixels();
    }
    @FXML
    private void reset() {
        zoom = 1.0;
        pixels = loadPixels(filename);
        updateGenerations(0);
        generationsNumber=0;
        drawPixels();
        algorithmChoiceBox.setDisable(false);
        startButton.setDisable(false);
        updateZoomLabel();
    }
    private void updateZoomLabel() {
        zoomLabel.setText(
                "Zoom: " + Math.round(zoom * 100) + "%"
        );
    }
    @FXML
    private void drawPixels() {
        if (pixels == null || pixels.length == 0
                || pixels[0].length == 0) {
            return;
        }

        GraphicsContext gc = canvas.getGraphicsContext2D();

        gc.clearRect(
                0, 0, canvas.getWidth(), canvas.getHeight()
        );

        int rows = pixels.length;
        int columns = pixels[0].length;

        double cellSize = baseCellSize * zoom;

        double gridWidth = columns * cellSize;
        double gridHeight = rows * cellSize;

        double startX = (canvas.getWidth() - gridWidth) / 2.0;
        double startY = (canvas.getHeight() - gridHeight) / 2.0;
        gc.setFill(Color.BLACK);
        /*
        switch(idk%7){
            case 0: gc.setFill(Color.RED);break;
            case 1: gc.setFill(Color.ORANGE);break;
            case 2: gc.setFill(Color.YELLOW);break;
            case 3: gc.setFill(Color.GREEN);break;
            case 4: gc.setFill(Color.BLUE);break;
            case 5: gc.setFill(Color.PURPLE);break;
            case 6: gc.setFill(Color.PINK);break;
            default: gc.setFill(Color.BLACK);
        }
        idk++;*/

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < pixels[row].length; col++) {
                if (pixels[row][col] == 1) {
                    gc.fillRect(
                            startX + col * cellSize,
                            startY + row * cellSize,
                            cellSize,
                            cellSize
                    );
                }
            }
        }
    }
    private int[][] loadPixels(String filename) {
        try {
            List<String> lines =
                    Files.readAllLines(Paths.get(filename));

            return lines.stream()
                    .filter(line -> !line.trim().isEmpty())
                    .map(line -> line.trim().split("\\s*,\\s*"))
                    .map(parts ->
                            Arrays.stream(parts)
                                    .mapToInt(Integer::parseInt)
                                    .toArray()
                    )
                    .toArray(int[][]::new);

        } catch (IOException e) {
            throw new RuntimeException(
                    "Could not load " + filename, e
            );
        }
    }
    @FXML
    private void start() {
        algorithmChoiceBox.setDisable(true);
        startButton.setDisable(true);
        resetButton.setDisable(true);
        try {
            maxTur = Integer.parseInt(maxTurTextField.getText().trim());
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid integer!");
        }
        start = System.currentTimeMillis();
        if(algorithmChoiceBox.getValue().equals("Structured")){
            timer = new AnimationTimer(){
                @Override
                public void handle(long now){
                    str();
                }
            };
            timer.start();
        }
        else if (algorithmChoiceBox.getValue().equals("Parallel")) {
            dzielniki(processorThreads);
            if (this.executor == null || this.executor.isShutdown()) {
                this.executor = Executors.newFixedThreadPool(processorThreads);
            }
            if (this.coordinatorExecutor == null || this.coordinatorExecutor.isShutdown()) {
                this.coordinatorExecutor = Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "Coordinator-Thread");
                    t.setDaemon(true);
                    return t;
                });
            }

            timer = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (calculating) return;
                    if (generationsNumber == maxTur) {
                        timer.stop();
                        executor.shutdown();
                        coordinatorExecutor.shutdown();
                        end = System.currentTimeMillis();
                        System.out.println("Koniec generacji");
                        System.out.println("Czas: " + (end - start) + "ms");
                        resetButton.setDisable(false);
                        return;
                    }
                    calculating = true;
                    temp = new int[rows][columns];

                    List<Callable<Void>> tasks = new ArrayList<>();
                    for (int i = 0; i < rows; i += xpx) {
                        for (int j = 0; j < columns; j += ypx) {
                            int someX = i;
                            int someY = j;
                            tasks.add(() -> {
                                prl(someX, someY);
                                return null;
                            });
                        }
                    }
                    Task<Void> backgroundTask = new Task<>() {
                        @Override
                        protected Void call() throws Exception {
                            List<Future<Void>> results = executor.invokeAll(tasks);
                            for (Future<Void> f : results) {
                                f.get();
                            }
                            return null;
                        }
                    };
                    backgroundTask.setOnSucceeded(e -> {
                        pixels = temp;
                        drawPixels();
                        updateGenerations(++generationsNumber);
                        calculating = false;
                    });
                    backgroundTask.setOnFailed(e -> {
                        backgroundTask.getException().printStackTrace();
                        calculating = false;
                    });
                    coordinatorExecutor.submit(backgroundTask);
                }
            };
            timer.start();
        }
        else{
            dzielniki(processorThreads);
            if (this.hz == null) {
                this.hz = Hazelcast.newHazelcastInstance(ClusterConfig.create());
                this.distExecutor = hz.getExecutorService(ClusterConfig.EXECUTOR_NAME);
                System.out.println("Cluster members: " + hz.getCluster().getMembers());
            }
            if (this.coordinatorExecutor == null || this.coordinatorExecutor.isShutdown()) {
                this.coordinatorExecutor = Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "Coordinator-Thread");
                    t.setDaemon(true);
                    return t;
                });
            }

            timer = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (calculating) return;
                    if (generationsNumber == maxTur) {
                        timer.stop();
                        hz.shutdown();
                        hz = null;
                        coordinatorExecutor.shutdown();
                        end = System.currentTimeMillis();
                        System.out.println("Koniec generacji");
                        System.out.println("Czas: " + (end - start) + "ms");
                        resetButton.setDisable(false);
                        return;
                    }
                    calculating = true;
                    temp = new int[rows][columns];

                    List<Callable<TileResult>> tasks = new ArrayList<>();
                    for (int i = 0; i < rows; i += xpx) {
                        for (int j = 0; j < columns; j += ypx) {
                            tasks.add(TileTask.of(pixels, i, j, xpx, ypx));
                        }
                    }

                    Task<List<TileResult>> backgroundTask = new Task<>() {
                        @Override
                        protected List<TileResult> call() throws Exception {
                            List<Future<TileResult>> futures = distExecutor.invokeAll(tasks);
                            List<TileResult> results = new ArrayList<>(futures.size());
                            for (Future<TileResult> f : futures) {
                                results.add(f.get());
                            }
                            return results;
                        }
                    };

                    backgroundTask.setOnSucceeded(e -> {
                        for (TileResult res : backgroundTask.getValue()) {
                            res.applyTo(temp);
                        }
                        pixels = temp;
                        drawPixels();
                        updateGenerations(++generationsNumber);
                        calculating = false;
                    });

                    backgroundTask.setOnFailed(e -> {
                        backgroundTask.getException().printStackTrace();
                        calculating = false;
                    });

                    coordinatorExecutor.submit(backgroundTask);
                }
            };
            timer.start();
        }
    }
    @FXML
    private void str(){
        int [][]temp= new int[rows][columns];
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < pixels[row].length; col++) {
                int neighbour=0;
                for(int i=row-1;i<=row+1;i++)
                    for(int j=col-1;j<=col+1;j++)
                        if((i>=0&&i<rows&&j>=0&&j<columns)&&!(i==row && j==col) && pixels[i][j] == 1)
                            neighbour++;
                if (pixels[row][col] == 1) {//S
                    if(neighbour>=4 && neighbour<=8)
                        temp[row][col]=1;
                }
                else{//B,R
                    if(neighbour==3)//B3
                        temp[row][col]=1;
                }
            }
        }
        pixels=temp;
        drawPixels();
        updateGenerations(++generationsNumber);
        if(generationsNumber==maxTur)
        {
            timer.stop();
            end = System.currentTimeMillis();
            System.out.println("Koniec generacji");
            System.out.println("Czas: " + (end - start) + "ms");
            resetButton.setDisable(false);
        }
    }
    @FXML
    private void prl(int xstart,int ystart){

        //https://www.geeksforgeeks.org/advance-java/parallel-programming-in-java/
        //https://www.geeksforgeeks.org/java/java-runtime-availableprocessors-method-with-examples/
        //https://www.baeldung.com/java-executor-service-tutorial
        //https://www.w3schools.com/java/java_try_catch_resources.asp

        for (int row = xstart; row < Math.min(xstart+xpx, rows); row++){
            for (int col = ystart; col < Math.min(ystart+ypx, columns); col++){
                int neighbour=0;
                for(int i=row-1;i<=row+1;i++)
                    for(int j=col-1;j<=col+1;j++)
                        if((i>=0&&i<rows&&j>=0&&j<columns)&&!(i==row && j==col) && pixels[i][j] == 1)
                            neighbour++;
                if (pixels[row][col] == 1){//S
                    if(neighbour>=4 && neighbour<=8)
                        temp[row][col]=1;
                }
                else{//B,R
                    if(neighbour==3)//B3
                        temp[row][col]=1;
                }
            }
        }
    }

    void dzielniki(int n){
        ArrayList<Integer> lista = new ArrayList<Integer>();
        int i=2;
        int tmp=n;
        while(i<=n)
        {
            while(n%i==0)
            {
                lista.add(i);
                n/=i;
            }
            i++;
        }
        //for(int liczba : lista)
          //  System.out.println(liczba);
        if(lista.size()==2){
            x=lista.get(0);y=lista.get(1);
        }
        else if(lista.isEmpty()){ x=1;y=1; }
        else if(lista.size()<2){ x=lista.get(0);y=1; }
        else{
            while(lista.size()>2){
                if(lista.get(0)*lista.get(1)<=lista.get(2)+1){
                    lista.set(0,lista.get(0)*lista.get(1));
                    lista.remove(1);
                    continue;
                }
                else if(lista.get(0)>=lista.get(1))lista.set(1,lista.get(1)*lista.get(2));
                else lista.set(0,lista.get(0)*lista.get(2));
                lista.remove(2);
            }
            x=lista.get(0);y=lista.get(1);
        }
        //System.out.println("Hello World: "+x+", "+y);
        if(tmp==2){
            x=2;y=1;
        }
        xpx = (int)Math.floor(rows/x);
        ypx = (int)Math.floor(columns/y);
    }
    private void updateGenerations(int x){
        generations.setText(
                "Epoka: "+x
        );
    }
}

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Image;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;

import org.openstreetmap.gui.jmapviewer.Coordinate;
import org.openstreetmap.gui.jmapviewer.JMapViewer;
import org.openstreetmap.gui.jmapviewer.MapPolygonImpl;
import org.openstreetmap.gui.jmapviewer.OsmTileLoader;
import org.openstreetmap.gui.jmapviewer.interfaces.TileLoaderListener;


// Declare class data
public class Driver {
	public static ArrayList<TripPoint> trip;
	public static String filename = "triplog.csv";
	public static int h1Distance = 0;
	public static int h2Distance = 0;
	 private static JComboBox<String> animationTime;
	    private static JCheckBox includeStops;
	    private static JMapViewer map;
	    private static IconMarker marker;
	    private static List<TripPoint> tripPoints;
	    private static int currentPoint = 0;
	    private static Timer timer;
	    private static List<Coordinate> routeCoordinates = new ArrayList<>();
	    private static MapPolygonImpl route;
	    private static ArrayList<TripPoint> animationTrip;
	    private static Image raccoonImage;

	    
	    public static void main(String[] args)
	            throws FileNotFoundException, IOException {

	        // Read trip data
	        TripPoint.readFile(filename);

	        h1Distance = TripPoint.h1StopDetection();
	        h2Distance = TripPoint.h2StopDetection();

	        trip = TripPoint.getTrip();

	        // Set up frame
	        JFrame frame = new JFrame();

	        frame.setSize(900, 650);
	        frame.setLayout(new BorderLayout());

	        frame.setTitle("Project 4 - Charles Duncan");
	        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

	  

	        // Map viewer
	        map = new JMapViewer();

	        Map<String, String> headers = new HashMap<>();

	        headers.put("User-Agent",
	            "TripMappingProject/1.0 (charlesduncan06@gmail.com)");

	        OsmTileLoader loader = new OsmTileLoader(map, headers);

	        map.getTileController().setTileLoader(loader);
	        TripPoint first = trip.get(0);

	        Coordinate start = new Coordinate(
	            first.getLat(),
	            first.getLon()
	        );

	      

	        // Load car image
	        raccoonImage = new ImageIcon("raccoon.png").getImage();

	        marker = new IconMarker(start, raccoonImage);

	        map.addMapMarker(marker);

	        frame.add(map, BorderLayout.CENTER);

	        // Controls
	        JPanel panel = new JPanel(
	            new FlowLayout(FlowLayout.LEFT, 30, 10)
	        );

	        includeStops = new JCheckBox("Include Stops");

	        String[] anTimes = {
	            "15 seconds",
	            "30 seconds",
	            "60 seconds",
	            "90 seconds"
	        };

	        animationTime = new JComboBox<>(anTimes);

	        JButton button = new JButton("Play");

	        panel.add(animationTime);
	        panel.add(includeStops);
	        panel.add(button);

	        frame.add(panel, BorderLayout.NORTH);

	        // Play button
	        button.addActionListener(e -> {
	            startAnimation();
	        });

	        frame.setVisible(true); }
	    
  

 private static void drawRoute() {

        List<Coordinate> coordinates = new ArrayList<>();

        for (TripPoint point : tripPoints) {

            coordinates.add(
                new Coordinate(point.getLat(), point.getLon())
            );
        }

        MapPolygonImpl route = new MapPolygonImpl(coordinates);

        map.addMapPolygon(route);
    }

 private static void centerMap(List<TripPoint> points) {

	    if (points == null || points.isEmpty()) {
	        return;
	    }

	    double minLat = points.get(0).getLat();
	    double maxLat = points.get(0).getLat();
	    double minLon = points.get(0).getLon();
	    double maxLon = points.get(0).getLon();

	    // Find the boundaries of the trip
	    for (TripPoint point : points) {

	        minLat = Math.min(minLat, point.getLat());
	        maxLat = Math.max(maxLat, point.getLat());

	        minLon = Math.min(minLon, point.getLon());
	        maxLon = Math.max(maxLon, point.getLon());
	    }

	    // Find the center of the trip
	    double centerLat = (minLat + maxLat) / 2;
	    double centerLon = (minLon + maxLon) / 2;

	    // Determine the zoom level
	    double span =Math.max(maxLat - minLat, maxLon - minLon);

	    int zoom;

	    if (span < 0.01) {
	        zoom = 16;
	    } else if (span < 0.03) {
	        zoom = 15;
	    } else if (span < 0.07) {
	        zoom = 14;
	    } else if (span < 0.15) {
	        zoom = 13;
	    } else if (span < 0.3) {
	        zoom = 12;
	    } else if (span < 0.6) {
	        zoom = 11;
	    } else if (span < 1.2) {
	        zoom = 10;
	    } else if (span < 2.5) {
	        zoom = 9;
	    } else if (span < 5) {
	        zoom = 8;
	    } else if (span < 10) {
	        zoom = 7;
	    } else {
	        zoom = 6;
	    }

	    map.setDisplayPosition(
	        new Coordinate(centerLat, centerLon), zoom
	    );
	}
 private static void startAnimation() {

	    // Choose which points to animate
	    if (includeStops.isSelected()) {
	        animationTrip = TripPoint.getTrip();
	    }
	    else {
	        animationTrip = TripPoint.getMovingTrip();
	    }
	    
	    centerMap(animationTrip);

	    if (animationTrip.isEmpty()) {
	        return;
	    }
	    routeCoordinates.clear();

	    route = new MapPolygonImpl(routeCoordinates);
	    map.addMapPolygon(route);
	    // Stop previous animation
	    if (timer != null && timer.isRunning()) {
	        timer.stop();
	    }

	    currentPoint = 0;

	    // Get selected animation duration
	    int seconds = Integer.parseInt(
	        animationTime.getSelectedItem().toString().split(" ")[0]
	    );

	    // Calculate time between points
	    int delay = Math.max(
	        1,
	        (seconds * 1000) / animationTrip.size()
	    );

	    timer = new Timer(delay, e -> {

	        if (currentPoint >= animationTrip.size()) {
	            timer.stop();
	            return;
	        }

	        // Get next TripPoint
	        TripPoint point = animationTrip.get(currentPoint);

	        // Create new coordinate
	        Coordinate coordinate = new Coordinate(
	            point.getLat(),
	            point.getLon()
	        );

	        // Replace marker at new coordinate
	        map.removeMapMarker(marker);

	        marker = new IconMarker(coordinate, raccoonImage);

	        map.addMapMarker(marker);
	        routeCoordinates.add(coordinate);
	        map.repaint();

	        // Center map on marker
	    

	        map.repaint();

	        currentPoint++;
	    });

	    timer.start();
	} }

        
        
        // Set up mapViewer
        
        
        // Add listeners for GUI components
        

        // Set the map center and zoom level
        

    // Animate the trip based on selections from the GUI components
    
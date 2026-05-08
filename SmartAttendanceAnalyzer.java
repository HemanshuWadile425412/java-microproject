import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import java.util.List;

/*
 SMART ATTENDANCE ANALYZER
 Advanced Java Project
 */

public class SmartAttendanceAnalyzer extends JFrame {

    private JTextField subjectField;
    private JTextField totalClassesField;
    private JTextField attendedClassesField;
    private JTextArea outputArea;

    private AttendanceManager manager;

    public SmartAttendanceAnalyzer() {

        manager = new AttendanceManager();

        setTitle("Smart Attendance Analyzer");
        setSize(800,600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel inputPanel = new JPanel(new GridLayout(4,2));

        inputPanel.add(new JLabel("Subject:"));
        subjectField = new JTextField();
        inputPanel.add(subjectField);

        inputPanel.add(new JLabel("Total Classes:"));
        totalClassesField = new JTextField();
        inputPanel.add(totalClassesField);

        inputPanel.add(new JLabel("Classes Attended:"));
        attendedClassesField = new JTextField();
        inputPanel.add(attendedClassesField);

        JButton addButton = new JButton("Add Record");
        JButton analyzeButton = new JButton("Analyze Attendance");

        inputPanel.add(addButton);
        inputPanel.add(analyzeButton);

        add(inputPanel,BorderLayout.NORTH);

        outputArea = new JTextArea();
        outputArea.setFont(new Font("Monospaced",Font.PLAIN,14));
        add(new JScrollPane(outputArea),BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel();

        JButton predictButton = new JButton("Predict Future Attendance");
        JButton bunkButton = new JButton("Safe Bunk Calculator");
        JButton saveButton = new JButton("Save Data");
        JButton loadButton = new JButton("Load Data");
        JButton chartButton = new JButton("Show Statistics");

        bottomPanel.add(predictButton);
        bottomPanel.add(bunkButton);
        bottomPanel.add(saveButton);
        bottomPanel.add(loadButton);
        bottomPanel.add(chartButton);

        add(bottomPanel,BorderLayout.SOUTH);

        addButton.addActionListener(e -> addRecord());
        analyzeButton.addActionListener(e -> analyze());
        predictButton.addActionListener(e -> predict());
        bunkButton.addActionListener(e -> bunkCalculator());
        saveButton.addActionListener(e -> manager.saveData());
        loadButton.addActionListener(e -> manager.loadData());
        chartButton.addActionListener(e -> showChart());

        new ReminderThread(manager).start();
    }

    private void addRecord() {
        try {

            String subject = subjectField.getText();
            int total = Integer.parseInt(totalClassesField.getText());
            int attended = Integer.parseInt(attendedClassesField.getText());

            manager.addRecord(new AttendanceRecord(subject,total,attended));

            outputArea.append("Record Added: "+subject+"\n");

        } catch(Exception ex) {
            JOptionPane.showMessageDialog(this,"Invalid input!");
        }
    }

    private void analyze() {

        outputArea.append("\nAttendance Report\n");
        outputArea.append("========================\n");

        for(AttendanceRecord r : manager.getRecords()) {

            double percent = r.getAttendancePercent();

            outputArea.append("Subject: "+r.subject+"\n");
            outputArea.append("Attendance: "+percent+"%\n");

            if(percent < 75)
                outputArea.append("⚠ Warning: Below required attendance\n");

            outputArea.append("\n");
        }

    }

    private void predict() {

        String subject = JOptionPane.showInputDialog("Enter Subject");

        AttendanceRecord r = manager.getSubject(subject);

        if(r == null) return;

        int future = Integer.parseInt(
                JOptionPane.showInputDialog("Future classes expected")
        );

        double predicted =
                ((double)(r.attended + future)/(r.total + future))*100;

        outputArea.append("Predicted Attendance for "+subject+" = "
                +predicted+"%\n");
    }

   private void bunkCalculator() {

    String subject = JOptionPane.showInputDialog("Enter Subject");

    AttendanceRecord r = manager.getSubject(subject);

    if(r == null) return;

    double currentPercent =
            ((double) r.attended / r.total) * 100;

    if(currentPercent < 75) {

        outputArea.append("Attendance already below 75%. "
                + "You cannot bunk any classes.\n");

        return;
    }

    int bunk = 0;

    while(true) {

        double percent =
                ((double) r.attended / (r.total + bunk)) * 100;

        if(percent < 75)
            break;

        bunk++;
    }

    bunk--;

    outputArea.append("Safe bunks allowed for "
            + subject + " = " + bunk + "\n");
}

    private void showChart() {

        JFrame frame = new JFrame("Attendance Chart");
        frame.setSize(500,400);

        frame.add(new ChartPanel(manager.getRecords()));

        frame.setVisible(true);
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            new SmartAttendanceAnalyzer().setVisible(true);

        });
    }
}


/* Attendance Record */

class AttendanceRecord implements Serializable {

    String subject;
    int total;
    int attended;

    public AttendanceRecord(String subject,int total,int attended) {

        this.subject = subject;
        this.total = total;
        this.attended = attended;
    }

    public double getAttendancePercent() {

        if(total == 0) return 0;

        return ((double)attended/total)*100;
    }
}


/* Attendance Manager */

class AttendanceManager {

    private List<AttendanceRecord> records = new ArrayList<>();

    public void addRecord(AttendanceRecord r) {

        records.add(r);
    }

    public List<AttendanceRecord> getRecords() {

        return records;
    }

    public AttendanceRecord getSubject(String name) {

        for(AttendanceRecord r : records) {

            if(r.subject.equalsIgnoreCase(name))
                return r;
        }

        return null;
    }

    public void saveData() {

        try {

            ObjectOutputStream out =
                    new ObjectOutputStream(
                            new FileOutputStream("attendance.dat"));

            out.writeObject(records);

            out.close();

        } catch(Exception e) {

            System.out.println("Save error");
        }
    }

    public void loadData() {

        try {

            ObjectInputStream in =
                    new ObjectInputStream(
                            new FileInputStream("attendance.dat"));

            records = (List<AttendanceRecord>) in.readObject();

            in.close();

        } catch(Exception e) {

            System.out.println("Load error");
        }
    }
}


/* Reminder Thread */

class ReminderThread extends Thread {

    AttendanceManager manager;

    public ReminderThread(AttendanceManager manager) {

        this.manager = manager;
    }

    public void run() {

        while(true) {

            try {

                Thread.sleep(30000);

                for(AttendanceRecord r : manager.getRecords()) {

                    if(r.getAttendancePercent() < 75) {

                        System.out.println(
                                "Reminder: Improve attendance in "
                                + r.subject);
                    }
                }

            } catch(Exception e) { }
        }
    }
}


/* Chart Panel */

class ChartPanel extends JPanel {

    private List<AttendanceRecord> records;

    public ChartPanel(List<AttendanceRecord> records) {
        this.records = records;
    }

    protected void paintComponent(Graphics g) {

        super.paintComponent(g);

        int width = getWidth();
        int height = getHeight();

        int margin = 50;

        // Draw axes
        g.drawLine(margin, height - margin, width - margin, height - margin); // X axis
        g.drawLine(margin, margin, margin, height - margin); // Y axis

        // Y-axis labels (0 to 100%)
        for(int i = 0; i <= 100; i += 20) {

            int y = height - margin - (i * (height - 2 * margin) / 100);

            g.drawString(i + "%", 10, y + 5);
            g.drawLine(margin - 5, y, margin, y);
        }

        int barWidth = 50;
        int x = margin + 40;

        for(AttendanceRecord r : records) {

            double percent = r.getAttendancePercent();

            int barHeight = (int)(percent * (height - 2 * margin) / 100);

            int y = height - margin - barHeight;

            g.setColor(Color.BLUE);
            g.fillRect(x, y, barWidth, barHeight);

            g.setColor(Color.BLACK);

            // Subject label (X axis)
            g.drawString(r.subject, x, height - margin + 20);

            // Percentage value above bar
            g.drawString(String.format("%.1f%%", percent), x, y - 5);

            x += 100;
        }

        // Axis titles
        g.drawString("Subjects", width / 2, height - 10);
        g.drawString("Attendance %", 5, margin - 10);
    }
}
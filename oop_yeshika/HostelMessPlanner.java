import java.awt.*;
import java.io.*;
import java.util.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class HostelMessPlanner {

    static class MenuItem {
        private final String id;
        private final String name;
        public MenuItem(String name) {
            this.name = name;
            this.id = String.valueOf(name.hashCode());
        }
        public String getName() { return name; }
        public String toString() { return name; }
    }

    static class DayMenu {
        String dayName;
        String breakfast = "";
        String lunch = "";
        String snacks = "";
        String dinner = "";

        DayMenu(String dayName) { this.dayName = dayName; }
        public String toString() {
            return dayName + ":\nBreakfast: " + breakfast + "\nLunch: " + lunch + "\nSnacks: " + snacks + "\nDinner: " + dinner;
        }
    }

    static class MenuManager {
        private final File menuFile;
        private final File suggestionsFile;

        private final java.util.List<String> days = Arrays.asList(
                "Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"
        );

        public MenuManager(String menu, String suggest) {
            menuFile = new File(menu);
            suggestionsFile = new File(suggest);
        }

        public Map<String, DayMenu> loadMenu() {
            Map<String, DayMenu> map = new LinkedHashMap<>();
            for (String d : days) map.put(d, new DayMenu(d));
            if (!menuFile.exists()) return map;

            try (BufferedReader br = new BufferedReader(new FileReader(menuFile))) {
                String line; DayMenu dm = null;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.endsWith(":")) {
                        String day = line.replace(":", "").trim();
                        dm = map.get(day);
                    } else if (dm != null && line.contains("=")) {
                        String[] kv = line.split("=", 2);
                        switch (kv[0].trim().toLowerCase()) {
                            case "breakfast": dm.breakfast = kv[1].trim(); break;
                            case "lunch": dm.lunch = kv[1].trim(); break;
                            case "snacks": dm.snacks = kv[1].trim(); break;
                            case "dinner": dm.dinner = kv[1].trim(); break;
                        }
                    }
                }
            } catch (Exception ignored) {}
            return map;
        }

        public boolean saveMenu(Map<String, DayMenu> weekly) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(menuFile))) {
                for (String d : weekly.keySet()) {
                    DayMenu dm = weekly.get(d);
                    pw.println(d + ":");
                    pw.println("Breakfast=" + dm.breakfast);
                    pw.println("Lunch=" + dm.lunch);
                    pw.println("Snacks=" + dm.snacks);
                    pw.println("Dinner=" + dm.dinner);
                    pw.println();
                }
                return true;
            } catch (Exception e) { return false; }
        }

        public boolean addSuggestion(String s) {
            if (s == null || s.isEmpty()) return false;
            try (PrintWriter pw = new PrintWriter(new FileWriter(suggestionsFile, true))) {
                pw.println(s);
                return true;
            } catch (Exception e) { return false; }
        }

        public java.util.List<String> loadSuggestions() {
            java.util.List<String> list = new ArrayList<>();
            if (!suggestionsFile.exists()) return list;
            try (BufferedReader br = new BufferedReader(new FileReader(suggestionsFile))) {
                String x; while ((x = br.readLine()) != null) list.add(x);
            } catch (Exception ignored) {}
            return list;
        }
    }

    static class AdminPanel extends JPanel {
        MenuManager manager;
        Map<String, DayMenu> weekly;
        JComboBox<String> day;
        JTextField bf, ln, sn, dn;
        DefaultTableModel model;

        AdminPanel(MenuManager m) {
            manager = m;
            weekly = m.loadMenu();
            setLayout(new BorderLayout(5,5));

            JPanel form = new JPanel(new GridLayout(5,2,4,4));
            form.setBorder(BorderFactory.createTitledBorder("Menu Editor"));

            day = new JComboBox<>(weekly.keySet().toArray(new String[0]));
            bf = new JTextField(); ln = new JTextField(); sn = new JTextField(); dn = new JTextField();

            form.add(new JLabel("Day:")); form.add(day);
            form.add(new JLabel("Breakfast:")); form.add(bf);
            form.add(new JLabel("Lunch:")); form.add(ln);
            form.add(new JLabel("Snacks:")); form.add(sn);
            form.add(new JLabel("Dinner:")); form.add(dn);
            add(form, BorderLayout.NORTH);

            model = new DefaultTableModel(new String[]{"Day","Breakfast","Lunch","Snacks","Dinner"},0);
            JTable table = new JTable(model);
            add(new JScrollPane(table), BorderLayout.CENTER);

            JButton add = new JButton("Add/Update");
            JButton del = new JButton("Delete");
            JButton save = new JButton("Save");
            JButton load = new JButton("Load");

            JPanel p = new JPanel();
            p.add(add); p.add(del); p.add(save); p.add(load);
            add(p, BorderLayout.SOUTH);

            day.addActionListener(e -> loadFields());
            add.addActionListener(e -> update());
            del.addActionListener(e -> del());
            save.addActionListener(e -> save());
            load.addActionListener(e -> loadFile());

            refresh();
            loadFields();
        }

        void loadFields() {
            DayMenu dm = weekly.get(day.getSelectedItem());
            bf.setText(dm.breakfast); ln.setText(dm.lunch); sn.setText(dm.snacks); dn.setText(dm.dinner);
        }

        void update() {
            DayMenu dm = weekly.get(day.getSelectedItem());
            dm.breakfast = bf.getText(); dm.lunch = ln.getText();
            dm.snacks = sn.getText(); dm.dinner = dn.getText();
            refresh();
            JOptionPane.showMessageDialog(this,"Updated!");
        }

        void del() {
            String d = (String) day.getSelectedItem();
            weekly.put(d,new DayMenu(d));
            refresh();
        }

        void save() {
            if (manager.saveMenu(weekly)) JOptionPane.showMessageDialog(this,"Saved!");
        }

        void loadFile() {
            weekly = manager.loadMenu();
            refresh();
        }

        void refresh() {
            model.setRowCount(0);
            for (String d : weekly.keySet()) {
                DayMenu dm = weekly.get(d);
                model.addRow(new Object[]{d,dm.breakfast,dm.lunch,dm.snacks,dm.dinner});
            }
        }
    }

    static class StudentPanel extends JPanel {
        StudentPanel(MenuManager m, AdminPanel a) {
            setLayout(new BorderLayout(5,5));

            JComboBox<String> cb = new JComboBox<>(new String[]{
                    "All","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"
            });
            DefaultTableModel model = new DefaultTableModel(new String[]{"Day","Breakfast","Lunch","Snacks","Dinner"},0);
            JTable table = new JTable(model);

            JButton reload = new JButton("Reload");
            reload.addActionListener(e -> fill(model, cb, m, a));

            JPanel top = new JPanel();
            top.add(new JLabel("Day:"));
            top.add(cb);
            top.add(reload);
            add(top, BorderLayout.NORTH);

            add(new JScrollPane(table), BorderLayout.CENTER);

            JTextField sug = new JTextField(25);
            JButton send = new JButton("Suggest");
            send.addActionListener(e -> {
                if (m.addSuggestion(sug.getText())) JOptionPane.showMessageDialog(this,"Thanks!");
                sug.setText("");
            });

            JPanel bottom = new JPanel();
            bottom.add(sug); bottom.add(send);
            add(bottom, BorderLayout.SOUTH);

            cb.addActionListener(e -> fill(model, cb, m, a));
            fill(model, cb, m, a);
        }

        void fill(DefaultTableModel model, JComboBox<String> cb, MenuManager m, AdminPanel a) {
            model.setRowCount(0);
            Map<String, DayMenu> w = a.weekly;
            String f = (String) cb.getSelectedItem();
            for (String d : w.keySet()) {
                if (!f.equals("All") && !f.equals(d)) continue;
                DayMenu dm = w.get(d);
                model.addRow(new Object[]{d,dm.breakfast,dm.lunch,dm.snacks,dm.dinner});
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MenuManager m = new MenuManager("menu.txt","suggestions.txt");
            AdminPanel a = new AdminPanel(m);
            StudentPanel s = new StudentPanel(m,a);

            JFrame f = new JFrame("Hostel Mess Menu Planner");
            JTabbedPane tabs = new JTabbedPane();
            tabs.add("Admin", a);
            tabs.add("Student", s);

            f.add(tabs);
            f.setSize(900,600);
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}

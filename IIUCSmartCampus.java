import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.Timer;
import java.util.function.*;
import java.util.stream.*;

/** IIUC Smart Campus: Student, Professor and Admin panels. Java Swing, no external libraries. */
public class IIUCSmartCampus {

    // ===================== DATA =====================
    static class Tx implements Serializable { String label, date; int amt; Tx(String l, int a) { label = l; amt = a; date = now(); } }
    static class Acct implements Serializable { String id, name, pw, dept, sem; int bal; boolean blocked; List<Tx> tx = new ArrayList<>(); }
    static class Course implements Serializable { String code, title, dept, sem, prof = ""; List<String> students = new ArrayList<>(); }
    static class Cls implements Serializable { int id; String course, day, time, room; }
    static class Doc implements Serializable { int id; String course, name, by, date; byte[] data; boolean shared; }
    static class Sub implements Serializable { int id; String course, prof, reg, type, name, date; byte[] data; }
    static class Ct implements Serializable { int id, no; String course, date, time, room; boolean pub; }
    static class DB implements Serializable {
        List<String> depts = new ArrayList<>(), sems = new ArrayList<>(), rooms = new ArrayList<>();
        List<Acct> students = new ArrayList<>(), profs = new ArrayList<>();
        List<Course> courses = new ArrayList<>();
        List<Cls> routine = new ArrayList<>();
        Map<String, Map<String, int[]>> ct = new HashMap<>();
        Map<String, Map<String, Integer>> asg = new HashMap<>();
        List<Ct> sched = new ArrayList<>();
        List<Doc> docs = new ArrayList<>();
        List<Sub> subs = new ArrayList<>();
        int uid = 10;
    }

    static DB db;
    static final File FILE = new File(System.getProperty("user.home"), ".iiuc_smart_campus.dat");
    static final String[] DAYS = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
    static final String[] SEMS = {"1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th"};

    static String now() { return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")); }
    static String today() { return DAYS[LocalDate.now().getDayOfWeek().getValue() % 7]; }
    static String isoToday() { return LocalDate.now().toString(); }
    static int mins(String t) { return Integer.parseInt(t.substring(0, 2)) * 60 + Integer.parseInt(t.substring(3, 5)); }
    static int nowMin() { LocalTime t = LocalTime.now(); return t.getHour() * 60 + t.getMinute(); }
    static String hhmm(LocalTime t) { return String.format("%02d:%02d", t.getHour(), t.getMinute()); }

    static Acct ac(String id, String n, String pw, String d, String s, int bal, Object... tx) {
        Acct a = new Acct(); a.id = id; a.name = n; a.pw = pw; a.dept = d; a.sem = s; a.bal = bal;
        for (int i = 0; i + 1 < tx.length; i += 2) a.tx.add(new Tx((String) tx[i], (Integer) tx[i + 1]));
        return a;
    }
    static Course course(String code, String title, String dept, String sem, String prof, String... st) {
        Course c = new Course(); c.code = code; c.title = title; c.dept = dept; c.sem = sem; c.prof = prof; c.students.addAll(List.of(st)); return c;
    }
    static Cls cls(DB d, String course, String day, String time, String room) {
        Cls c = new Cls(); c.id = d.uid++; c.course = course; c.day = day; c.time = time; c.room = room; return c;
    }
    static Ct ctEntry(DB d, String course, int no, String date, String time, String room, boolean pub) {
        Ct c = new Ct(); c.id = d.uid++; c.course = course; c.no = no; c.date = date; c.time = time; c.room = room; c.pub = pub; return c;
    }

    static DB seed() {
        DB d = new DB();
        d.depts.addAll(List.of("CSE", "EEE", "BBA"));
        d.sems.addAll(List.of(SEMS));
        d.rooms.addAll(List.of("Room 101", "Room 204", "Room 301", "Lab 1", "Lab 2", "Auditorium"));
        d.students.add(ac("C221001", "Nusrat Jahan", "1234", "CSE", "6th", 1250, "Wallet recharge (bKash)", 1500, "Cafeteria", -250));
        d.students.add(ac("C221002", "Arif Hasan", "1234", "CSE", "6th", 600, "Wallet recharge (Nagad)", 600));
        d.students.add(ac("C221003", "Tania Sultana", "1234", "CSE", "6th", 900, "Wallet recharge (Bank)", 900));
        d.profs.add(ac("F-1001", "Dr. Rahim Uddin", "prof123", "CSE", null, 2000, "Wallet recharge (bKash)", 2500, "Cafeteria", -500));
        d.profs.add(ac("F-1002", "Ms. Farzana Akter", "prof123", "CSE", null, 1500, "Wallet recharge (Bank)", 1500));
        d.courses.add(course("CSE-3101", "Data Structures", "CSE", "6th", "F-1001", "C221001", "C221002", "C221003"));
        d.courses.add(course("CSE-3103", "Database Systems", "CSE", "6th", "F-1002", "C221001", "C221002", "C221003"));
        d.routine.add(cls(d, "CSE-3101", today(), hhmm(LocalTime.now().plusMinutes(21)), "Room 204"));
        d.routine.add(cls(d, "CSE-3101", "Tue", "09:00", "Room 204"));
        d.routine.add(cls(d, "CSE-3103", "Mon", "11:30", "Room 301"));
        d.routine.add(cls(d, "CSE-3103", "Wed", "11:30", "Room 301"));
        setCt(d, "CSE-3101", "C221001", 1, 16); setCt(d, "CSE-3101", "C221001", 2, 14);
        setCt(d, "CSE-3101", "C221002", 1, 12); setCt(d, "CSE-3101", "C221003", 1, 18);
        setCt(d, "CSE-3103", "C221001", 1, 15); setCt(d, "CSE-3103", "C221002", 1, 11); setCt(d, "CSE-3103", "C221003", 1, 17);
        for (String[] a : new String[][]{{"CSE-3101", "C221001", "9"}, {"CSE-3101", "C221002", "7"}, {"CSE-3101", "C221003", "8"},
                {"CSE-3103", "C221001", "8"}, {"CSE-3103", "C221002", "6"}, {"CSE-3103", "C221003", "9"}})
            d.asg.computeIfAbsent(a[0], k -> new HashMap<>()).put(a[1], Integer.parseInt(a[2]));
        d.sched.add(ctEntry(d, "CSE-3101", 3, LocalDate.now().plusDays(5).toString(), "10:00", "Room 204", true));
        d.sched.add(ctEntry(d, "CSE-3103", 2, LocalDate.now().plusDays(6).toString(), "11:30", "Room 301", false));
        return d;
    }
    static void setCt(DB d, String code, String reg, int no, int v) {
        d.ct.computeIfAbsent(code, k -> new HashMap<>()).computeIfAbsent(reg, k -> new int[]{-1, -1, -1})[no - 1] = v;
    }
    static int[] ctRow(String code, String reg) {
        Map<String, int[]> m = db.ct.get(code); int[] a = m == null ? null : m.get(reg);
        return a == null ? new int[]{-1, -1, -1} : a;
    }
    static void persist() {
        try (ObjectOutputStream o = new ObjectOutputStream(new FileOutputStream(FILE))) { o.writeObject(db); } catch (Exception e) { /* demo only */ }
    }
    static DB load() {
        try (ObjectInputStream i = new ObjectInputStream(new FileInputStream(FILE))) { return (DB) i.readObject(); } catch (Exception e) { return seed(); }
    }

    static Acct stu(String id) { return db.students.stream().filter(a -> a.id.equalsIgnoreCase(id)).findFirst().orElse(null); }
    static Acct prof(String id) { return db.profs.stream().filter(a -> a.id.equalsIgnoreCase(id)).findFirst().orElse(null); }
    static Course crs(String code) { return db.courses.stream().filter(c -> c.code.equals(code)).findFirst().orElse(null); }
    static String cl(Course c) { return c.code + " - " + c.title; }
    static String clc(String code) { Course c = crs(code); return c == null ? code : cl(c); }
    static String profName(String id) { Acct p = prof(id); return p == null ? "Unassigned" : p.name; }
    static String codeOf(Object s) { String t = String.valueOf(s); int i = t.indexOf(" - "); return i < 0 ? t : t.substring(0, i); }
    static String inParens(Object s) { String t = String.valueOf(s); return t.substring(t.lastIndexOf('(') + 1, t.lastIndexOf(')')); }
    static int cmpCls(Cls a, Cls b) {
        int d = Arrays.asList(DAYS).indexOf(a.day) - Arrays.asList(DAYS).indexOf(b.day);
        return d != 0 ? d : a.time.compareTo(b.time);
    }
    static String size(int n) { return n > 1048576 ? String.format("%.1f MB", n / 1048576.0) : Math.max(1, n / 1024) + " KB"; }

    // ===================== THEME + ANIMATION =====================
    static final class T {
        static boolean dark;
        static Color bg, card, ink, mute, pri, on, acc, line, bad;
        static Color c(int h) { return new Color(h); }
        static void apply() {
            if (!dark) { bg = c(0xEDF2EF); card = c(0xFFFFFF); ink = c(0x10261D); mute = c(0x5B7066); pri = c(0x0E5C43); on = c(0xFFFFFF); acc = c(0xF0A500); line = c(0xD5E0DA); bad = c(0xC2410C); }
            else { bg = c(0x0C1713); card = c(0x14241D); ink = c(0xE6F0EA); mute = c(0x8FA89B); pri = c(0x3DBE8B); on = c(0x07140F); acc = c(0xF5B93A); line = c(0x25392F); bad = c(0xFB923C); }
        }
        static Color mix(Color a, Color b, double t) {
            t = Math.max(0, Math.min(1, t));
            return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t), (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
        }
    }
    static boolean ANIM = true;

    static Timer tween(int delay, int ms, DoubleConsumer step, Runnable done) {
        long[] t0 = {0};
        Timer t = new Timer(16, null);
        t.setInitialDelay(delay);
        t.addActionListener(e -> {
            if (t0[0] == 0) t0[0] = System.nanoTime();
            double p = Math.min(1, (System.nanoTime() - t0[0]) / 1e6 / ms);
            step.accept(p);
            if (p >= 1) { t.stop(); if (done != null) done.run(); }
        });
        t.start();
        return t;
    }
    static double ease(double p) { return 1 - Math.pow(1 - Math.max(0, Math.min(1, p)), 3); }
    static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
    static Font f(int size, boolean bold) { return new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size); }

    // ===================== WIDGETS =====================
    static JLabel L(String t, int size, boolean bold, Color c) { JLabel l = new JLabel(t); l.setFont(f(size, bold)); l.setForeground(c); return l; }
    static JLabel h(String t) { return L(t, 18, true, T.ink); }
    static JLabel mute(String t) { return L(t, 13, false, T.mute); }
    static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    static class Btn extends JButton {
        double hv; boolean ghost, danger, small; Timer tm;
        Btn(String t, Runnable r) {
            super(t);
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setFont(f(13, true));
            if (r != null) addActionListener(e -> r.run());
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { to(1); }
                public void mouseExited(MouseEvent e) { to(0); }
            });
        }
        Btn ghost() { ghost = true; return this; }
        Btn danger() { danger = true; return this; }
        Btn small() { small = true; return this; }
        void to(double target) { if (tm != null) tm.stop(); double from = hv; tm = tween(0, 160, p -> { hv = from + (target - from) * p; repaint(); }, null); }
        public Dimension getPreferredSize() { FontMetrics fm = getFontMetrics(getFont()); return new Dimension(fm.stringWidth(getText()) + (small ? 22 : 34), small ? 28 : 38); }
        public Dimension getMaximumSize() { return getPreferredSize(); }
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            Color base = danger ? T.bad : ghost ? T.card : T.pri;
            Color fg = ghost ? T.ink : danger ? Color.WHITE : T.on;
            Color fill = ghost ? T.mix(T.card, T.line, hv) : T.mix(base, Color.WHITE, hv * 0.14);
            int o = getModel().isPressed() ? 1 : 0;
            g.setColor(fill); g.fillRoundRect(o, o, getWidth() - 1 - 2 * o, getHeight() - 1 - 2 * o, 12, 12);
            if (ghost) { g.setColor(T.line); g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12); }
            g.setFont(getFont()); g.setColor(fg);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    static class Chip extends JToggleButton {
        double sel; Consumer<Boolean> cb; Timer tm;
        Chip(String t, boolean on, Consumer<Boolean> cb) {
            super(t, on); sel = on ? 1 : 0; this.cb = cb;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setFont(f(13, true));
            addActionListener(e -> { boolean s = isSelected(); anim(s); if (cb != null) cb.accept(s); });
        }
        void setSel(boolean s) { setSelected(s); anim(s); }
        void anim(boolean s) { if (tm != null) tm.stop(); double from = sel; tm = tween(0, 200, p -> { sel = from + ((s ? 1 : 0) - from) * p; repaint(); }, null); }
        public Dimension getPreferredSize() { return new Dimension(getFontMetrics(getFont()).stringWidth(getText()) + 28, 32); }
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            g.setColor(T.mix(T.card, T.pri, sel)); g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 32, 32);
            g.setColor(T.mix(T.line, T.pri, sel)); g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 32, 32);
            g.setFont(getFont()); g.setColor(T.mix(T.ink, T.on, sel));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    static class Card extends JPanel {
        Card() { setOpaque(false); setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18)); }
        Card put(Component... cs) { for (Component c : cs) { ((JComponent) c).setAlignmentX(0f); add(c); add(Box.createVerticalStrut(8)); } return this; }
        public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            g.setColor(T.card); g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            g.setColor(T.line); g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            g.dispose();
        }
    }

    static JPanel cols(JComponent... cs) {
        JPanel p = new JPanel(new GridLayout(1, cs.length, 14, 0)) {
            public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false); for (JComponent c : cs) p.add(c); return p;
    }
    static JPanel grid(int n, JComponent... cs) {
        JPanel p = new JPanel(new GridLayout(0, n, 10, 10)) {
            public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false); for (JComponent c : cs) p.add(c); return p;
    }
    static JPanel flow(Component... cs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)) {
            public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false); for (Component c : cs) p.add(c); return p;
    }
    static JComponent li(String l, String r) {
        JPanel p = new JPanel(new BorderLayout(10, 0)) {
            protected void paintComponent(Graphics g) { g.setColor(T.line); g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1); }
            public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false); p.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        p.add(L(l, 14, false, T.ink), BorderLayout.WEST);
        if (r != null && !r.isEmpty()) p.add(L(r, 14, true, T.ink), BorderLayout.EAST);
        return p;
    }

    static class Row extends JPanel {
        long t0; boolean head, an; int idx; Timer tm;
        Row(double[] w, Object[] cells, boolean head, int idx) {
            super(new GridBagLayout()); this.head = head; this.idx = idx; an = ANIM && !head;
            setOpaque(false); setAlignmentX(0f); setBorder(BorderFactory.createEmptyBorder(7, 6, 7, 6));
            GridBagConstraints c = new GridBagConstraints();
            c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.WEST; c.insets = new Insets(0, 4, 0, 4);
            for (int j = 0; j < cells.length; j++) {
                c.gridx = j; c.weightx = w[j];
                Component k = cells[j] instanceof Component ? (Component) cells[j] : L(String.valueOf(cells[j]), head ? 12 : 14, head, head ? T.mute : T.ink);
                add(k, c);
            }
        }
        public void addNotify() {
            super.addNotify();
            if (an && tm == null) {
                t0 = System.nanoTime() + idx * 45_000_000L;
                tm = new Timer(16, e -> { repaint(); if ((System.nanoTime() - t0) / 1e6 > 400) tm.stop(); });
                tm.start();
            }
        }
        double p() { return an ? ease((System.nanoTime() - t0) / 1e6 / 380.0) : 1; }
        public void paint(Graphics g0) {
            double p = p();
            if (p >= 1) { super.paint(g0); return; }
            Graphics2D g = (Graphics2D) g0.create();
            g.translate(-(1 - p) * 24, 0); g.setComposite(AlphaComposite.SrcOver.derive((float) p));
            super.paint(g); g.dispose();
        }
        protected void paintComponent(Graphics g) { g.setColor(T.line); g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1); }
        public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    }
    static JComponent table(String[] heads, double[] w, List<Object[]> rows) {
        JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setOpaque(false);
        p.add(new Row(w, heads, true, 0));
        int i = 0;
        for (Object[] r : rows) p.add(new Row(w, r, false, i++));
        if (rows.isEmpty()) { JLabel m = mute("Nothing here yet."); m.setBorder(BorderFactory.createEmptyBorder(10, 6, 4, 0)); p.add(m); }
        return p;
    }

    static class Page extends JPanel implements Scrollable {
        long t0 = System.nanoTime(); boolean anim = ANIM; double shake; Timer tm;
        Page() { setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); setOpaque(false); setBorder(BorderFactory.createEmptyBorder(0, 0, 28, 0)); }
        Page add2(JComponent c) { c.setAlignmentX(0f); add(c); add(Box.createVerticalStrut(14)); return this; }
        public void addNotify() {
            super.addNotify();
            if (anim && tm == null) {
                t0 = System.nanoTime();
                tm = new Timer(16, e -> { repaint(); if ((System.nanoTime() - t0) / 1e6 > getComponentCount() * 40 + 800) tm.stop(); });
                tm.start();
            }
        }
        void shake() { tween(0, 450, p -> { shake = Math.sin(p * 22) * (1 - p) * 10; repaint(); }, () -> { shake = 0; repaint(); }); }
        protected void paintChildren(Graphics g0) {
            long el = (System.nanoTime() - t0) / 1_000_000; int k = 0;
            for (Component c : getComponents()) {
                if (c instanceof Box.Filler || !c.isVisible()) continue;
                double p = anim ? ease((el - k * 70) / 450.0) : 1; k++;
                Graphics2D g = (Graphics2D) g0.create();
                g.translate(c.getX() + shake, c.getY() + (1 - p) * 26);
                g.clipRect(0, 0, c.getWidth(), c.getHeight());
                if (p < 1) g.setComposite(AlphaComposite.SrcOver.derive((float) p));
                c.paint(g); g.dispose();
            }
        }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 28; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 240; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    static class Combo extends JComboBox<String> {
        Combo(Collection<String> items, String sel) {
            for (String s : items) addItem(s);
            if (sel != null) setSelectedItem(sel);
            setFont(f(14, false)); setBackground(T.bg); setForeground(T.ink);
            setBorder(new LineBorder(T.line, 1, true));
            setUI(new BasicComboBoxUI() {
                protected JButton createArrowButton() {
                    JButton b = new JButton("v"); b.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                    b.setContentAreaFilled(false); b.setFocusable(false); b.setForeground(T.mute); return b;
                }
            });
            setRenderer(new DefaultListCellRenderer() {
                public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean fo) {
                    JLabel c = (JLabel) super.getListCellRendererComponent(l, v, i, s, fo);
                    c.setBackground(s ? T.pri : T.card); c.setForeground(s ? T.on : T.ink);
                    c.setBorder(BorderFactory.createEmptyBorder(5, 9, 5, 9)); return c;
                }
            });
        }
        public Dimension getPreferredSize() { Dimension d = super.getPreferredSize(); return new Dimension(Math.max(120, d.width), 34); }
    }
    static Combo cb(Collection<String> items, String sel) { return new Combo(items, sel); }
    static JTextField tf(String v) {
        JTextField t = new JTextField(v); styleField(t); return t;
    }
    static void styleField(JTextField t) {
        t.setFont(f(14, false)); t.setBackground(T.bg); t.setForeground(T.ink); t.setCaretColor(T.ink);
        t.setBorder(BorderFactory.createCompoundBorder(new LineBorder(T.line, 1, true), BorderFactory.createEmptyBorder(6, 9, 6, 9)));
    }
    static JPanel lab(String s, JComponent c) {
        JPanel p = new JPanel(new BorderLayout(0, 3)); p.setOpaque(false);
        p.add(L(s, 12, false, T.mute), BorderLayout.NORTH); p.add(c); return p;
    }

    static class Count extends JLabel {
        int target; String pre; boolean started;
        Count(int t, int sz, Color c, String pre) { super(pre + "0"); target = t; this.pre = pre; setFont(f(sz, true)); setForeground(c); }
        public void addNotify() {
            super.addNotify();
            if (!started) { started = true; tween(120, 1000, p -> setText(pre + (int) (target * ease(p))), () -> setText(pre + target)); }
        }
    }

    static class Ring extends JComponent {
        int target; double prog; Color col; String suf;
        Ring(int pct, Color c, String suf) { target = pct; col = c; this.suf = suf; Dimension d = new Dimension(130, 130); setPreferredSize(d); setMaximumSize(d); }
        public void addNotify() { super.addNotify(); tween(200, 1300, p -> { prog = ease(p); repaint(); }, null); }
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            int s = 110, x = (getWidth() - s) / 2, y = (getHeight() - s) / 2;
            g.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(T.line); g.drawOval(x, y, s, s);
            g.setColor(col); g.drawArc(x, y, s, s, 90, -(int) (360.0 * target / 100 * prog));
            g.setFont(f(24, true)); g.setColor(T.ink);
            String t = (int) (target * prog) + suf; FontMetrics fm = g.getFontMetrics();
            g.drawString(t, (getWidth() - fm.stringWidth(t)) / 2, getHeight() / 2 + fm.getAscent() / 2 - 3);
            g.dispose();
        }
    }
    static class Bar extends JComponent {
        double frac, shown;
        Bar(double f) { frac = f; setPreferredSize(new Dimension(160, 10)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 10)); }
        public void addNotify() { super.addNotify(); tween(250, 1100, p -> { shown = ease(p); repaint(); }, null); }
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g); int h = 10, y = (getHeight() - h) / 2;
            g.setColor(T.bg); g.fillRoundRect(0, y, getWidth(), h, h, h);
            g.setColor(T.acc); g.fillRoundRect(0, y, (int) (getWidth() * frac * shown), h, h, h);
            g.dispose();
        }
    }
    static JComponent barRow(String label, int v, int max) {
        JPanel p = new JPanel(new BorderLayout(12, 0)) {
            public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        p.setOpaque(false); p.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        JLabel l = L(label, 14, false, T.ink); l.setPreferredSize(new Dimension(110, 20)); p.add(l, BorderLayout.WEST);
        if (v < 0) p.add(mute("Not submitted"), BorderLayout.CENTER);
        else { p.add(new Bar((double) v / max)); p.add(L(v + "/" + max, 14, true, T.ink), BorderLayout.EAST); }
        return p;
    }

    static class IdCard extends JComponent {
        Acct a; double phase, shine; int shown; Timer tm;
        IdCard(Acct a) { this.a = a; Dimension d = new Dimension(430, 210); setPreferredSize(d); setMaximumSize(d); }
        public void addNotify() {
            super.addNotify();
            int target = a.bal; tween(150, 1000, p -> { shown = (int) (target * ease(p)); repaint(); }, () -> { shown = target; repaint(); });
            tm = new Timer(33, e -> { phase = (phase + 0.012) % 1; shine = (shine + 0.006) % 1.8; repaint(); });
            tm.start();
        }
        public void removeNotify() { if (tm != null) tm.stop(); super.removeNotify(); }
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            int w = getWidth(), h = getHeight();
            Shape rr = new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 24, 24);
            g.setPaint(new GradientPaint(0, 0, T.mix(T.pri, Color.BLACK, T.dark ? 0.0 : 0.0), w, h, T.mix(T.pri, Color.BLACK, 0.55)));
            g.fill(rr); g.setClip(rr);
            double sx = -120 + shine * (w + 240) / 1.8 * 1.0;
            g.setPaint(new GradientPaint((float) sx, 0, new Color(255, 255, 255, 0), (float) sx + 60, 40, new Color(255, 255, 255, 40)));
            g.fill(new Polygon(new int[]{(int) sx, (int) sx + 70, (int) sx + 20, (int) sx - 50}, new int[]{0, 0, h, h}, 4));
            for (int k = 0; k < 3; k++) {
                double q = (phase + k / 3.0) % 1; int r = (int) (6 + q * 28);
                g.setColor(new Color(T.acc.getRed(), T.acc.getGreen(), T.acc.getBlue(), (int) (200 * (1 - q))));
                g.setStroke(new BasicStroke(2f)); g.drawOval(w - 50 - r, 40 - r, r * 2, r * 2);
            }
            g.setColor(Color.WHITE); g.setFont(f(12, false)); g.drawString("IIUC Cashless " + (a.sem != null ? "Student" : "Faculty") + " ID", 22, 32);
            g.setFont(f(22, true)); g.drawString(a.name, 22, 70);
            g.setFont(f(13, false)); g.drawString(a.id + " - " + a.dept + (a.sem != null ? " - " + a.sem + " semester" : ""), 22, 92);
            g.setFont(f(12, false)); g.drawString("Wallet balance", 22, 140);
            g.setFont(f(34, true)); g.drawString("Tk " + shown, 22, 178);
            if (a.blocked) { g.setColor(new Color(0, 0, 0, 170)); g.fillRect(0, 0, w, h); g.setColor(Color.WHITE); g.setFont(f(22, true)); g.drawString("Card blocked", w / 2 - 62, h / 2 + 8); }
            g.dispose();
        }
    }

    // ---- toasts + overlay ----
    static JFrame F;
    static final List<JComponent> toasts = new ArrayList<>();
    static void toast(String msg) {
        JLayeredPane lp = F.getLayeredPane();
        class Toast extends JPanel {
            float alpha = 1;
            Toast() {
                setOpaque(false); setLayout(new BorderLayout());
                JLabel l = new JLabel("<html><body style='width:290px'>" + esc(msg) + "</body></html>");
                l.setFont(f(13, false)); l.setForeground(T.bg); l.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16)); add(l);
            }
            public void paint(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create(); g.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, alpha))); super.paint(g); g.dispose();
            }
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create(); aa(g);
                g.setColor(T.ink); g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16); g.dispose();
            }
        }
        Toast t = new Toast();
        Dimension d = t.getPreferredSize();
        lp.add(t, JLayeredPane.POPUP_LAYER);
        toasts.add(t);
        layoutToasts();
        int targetX = lp.getWidth() - d.width - 18;
        tween(0, 380, p -> t.setBounds((int) (lp.getWidth() - (lp.getWidth() - targetX) * ease(p)), t.getY(), d.width, d.height), null);
        Timer life = new Timer(4800, e -> tween(0, 350, p -> { t.alpha = (float) (1 - p); t.repaint(); }, () -> { toasts.remove(t); lp.remove(t); lp.repaint(); layoutToasts(); }));
        life.setRepeats(false); life.start();
    }
    static void layoutToasts() {
        JLayeredPane lp = F.getLayeredPane(); int y = lp.getHeight() - 14;
        for (int i = toasts.size() - 1; i >= 0; i--) {
            JComponent t = toasts.get(i); Dimension d = t.getPreferredSize(); y -= d.height;
            t.setBounds(t.getX() == 0 ? lp.getWidth() : t.getX(), y, d.width, d.height);
            y -= 8;
        }
    }
    static void bad(String m) { toast(m); if (curPage != null) curPage.shake(); }

    static class Overlay extends JComponent {
        BufferedImage img; double p; int mode;
        protected void paintComponent(Graphics g0) {
            if (img == null) return;
            Graphics2D g = (Graphics2D) g0.create();
            if (mode == 2) g.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, 1 - p)));
            else { g.translate(0, (mode == 0 ? -1 : 1) * p * getHeight()); g.setComposite(AlphaComposite.SrcOver.derive((float) (1 - p * 0.35))); }
            g.drawImage(img, 0, 0, null); g.dispose();
        }
        void run(BufferedImage i, int m) {
            img = i; mode = m; p = 0; setVisible(true);
            tween(0, m == 2 ? 380 : 750, x -> { p = ease(x); repaint(); }, () -> { setVisible(false); img = null; });
        }
    }
    static final Overlay overlay = new Overlay();
    static BufferedImage snap() {
        Container c = F.getContentPane();
        if (c.getWidth() <= 0) return null;
        BufferedImage i = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = i.createGraphics(); c.paint(g); g.dispose(); return i;
    }
    static void swapContent(Container next, int mode) {
        BufferedImage old = snap();
        F.setContentPane((Container) next); F.validate();
        if (old != null) overlay.run(old, mode);
    }

    // ===================== LOGIN =====================
    static Acct cur; static String R = "Student", tab = "";
    static class LoginPanel extends JPanel {
        double ph, intro, shake; Timer tm, tin; String role = "Student";
        JTextField id = tf(""); JPasswordField pw = new JPasswordField("");
        JLabel idLab = L("Registration number", 12, false, T.mute), hint = L("", 13, false, T.mute);
        List<Chip> chips = new ArrayList<>();
        static final String[][] H = {{"Student", "Registration number", "C221001 / 1234"}, {"Professor", "Faculty ID", "F-1001 / prof123"}, {"Admin", "Admin ID", "admin / admin123"}};
        LoginPanel() {
            setLayout(new GridBagLayout()); setBackground(T.pri);
            styleField(pw);
            Card c = new Card() {
                public Dimension getPreferredSize() { return new Dimension(430, super.getPreferredSize().height); }
                public Dimension getMaximumSize() { return getPreferredSize(); }
            };
            JPanel roles = new JPanel(new GridLayout(1, 3, 8, 0)); roles.setOpaque(false);
            for (String[] r : H) {
                Chip ch = new Chip(r[0], r[0].equals(role), null);
                ch.addActionListener(e -> setRole(r[0]));
                chips.add(ch); roles.add(ch);
            }
            Btn go = new Btn("Sign in", this::submit);
            ActionListener enter = e -> submit();
            id.addActionListener(enter); pw.addActionListener(enter);
            JLabel pwLab = L("Password", 12, false, T.mute);
            JPanel idP = new JPanel(new BorderLayout(0, 3)); idP.setOpaque(false); idP.add(idLab, BorderLayout.NORTH); idP.add(id);
            JPanel pwP = new JPanel(new BorderLayout(0, 3)); pwP.setOpaque(false); pwP.add(pwLab, BorderLayout.NORTH); pwP.add(pw);
            go.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            c.put(L("IIUC Smart Campus", 28, true, T.ink), mute("Sign in to your panel."), roles, idP, pwP, flow(go), hint);
            add(c);
            setRole("Student");
        }
        void setRole(String r) {
            role = r; R = r;
            for (int i = 0; i < H.length; i++) { chips.get(i).setSel(H[i][0].equals(r)); if (H[i][0].equals(r)) { idLab.setText(H[i][1]); hint.setText("Demo sign-in: " + H[i][2]); } }
        }
        void submit() {
            String i = id.getText().trim(), p = new String(pw.getPassword()); Acct u = null;
            if (role.equals("Student")) { Acct s = stu(i); if (s != null && s.pw.equals(p)) u = s; }
            else if (role.equals("Professor")) { Acct s = prof(i); if (s != null && s.pw.equals(p)) u = s; }
            else if (i.equals("admin") && p.equals("admin123")) { u = new Acct(); u.id = "admin"; u.name = "University Admin"; }
            if (u == null) { tween(0, 450, x -> { shake = Math.sin(x * 22) * (1 - x) * 12; repaint(); }, () -> { shake = 0; repaint(); }); return; }
            cur = u; R = role; tab = TABS.get(role)[0];
            startReminders(); buildApp(true);
        }
        public void addNotify() {
            super.addNotify();
            tm = new Timer(33, e -> { ph += 0.01; repaint(); }); tm.start();
            tin = tween(0, 900, p -> { intro = ease(p); repaint(); }, null);
        }
        public void removeNotify() { if (tm != null) tm.stop(); super.removeNotify(); }
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            g.setColor(T.pri); g.fillRect(0, 0, getWidth(), getHeight());
            Color a = new Color(T.acc.getRed(), T.acc.getGreen(), T.acc.getBlue(), 60);
            double[][] b = {{0.1, 0.15, 340}, {0.9, 0.8, 260}, {0.6, 0.1, 160}, {0.2, 0.85, 200}};
            for (int i = 0; i < b.length; i++) {
                double x = b[i][0] * getWidth() + Math.sin(ph + i * 1.7) * 60, y = b[i][1] * getHeight() + Math.cos(ph * 0.8 + i) * 50, r = b[i][2];
                g.setColor(a); g.fill(new Ellipse2D.Double(x - r / 2, y - r / 2, r, r));
            }
            g.dispose();
        }
        protected void paintChildren(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.translate(shake, (1 - intro) * 70); g.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, intro))));
            super.paintChildren(g); g.dispose();
        }
    }

    // ===================== APP SHELL =====================
    static final Map<String, String[]> TABS = new HashMap<>();
    static {
        TABS.put("Student", new String[]{"Dashboard", "Routine", "Marks", "Documents", "Submissions", "Wallet"});
        TABS.put("Professor", new String[]{"Dashboard", "Courses", "Routine", "Students", "Marks", "Documents", "CT schedule", "Submissions", "Wallet"});
        TABS.put("Admin", new String[]{"Overview", "Students", "Professors", "Departments", "Courses", "Routine", "CT monitor"});
    }
    static JScrollPane sp; static JLabel titleL; static Page curPage; static final List<NavBtn> navs = new ArrayList<>();
    static final List<String> notes = new ArrayList<>(); static final Set<String> fired = new HashSet<>();
    static String selCode = "", selProf = ""; static int selCt = 1; static String edS, edP; static int edR = -1;
    static final Set<String> days = new LinkedHashSet<>(List.of("Sun"));

    static class NavBtn extends JButton {
        double hv, sel; boolean on;
        NavBtn(String t) {
            super(t); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false); setFont(f(14, true));
            setHorizontalAlignment(LEFT); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40)); setPreferredSize(new Dimension(190, 40)); setAlignmentX(0f);
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { anim(true); }
                public void mouseExited(MouseEvent e) { anim(false); }
            });
        }
        void anim(boolean hover) { double f0 = hv; tween(0, 150, p -> { hv = f0 + ((hover ? 1 : 0) - f0) * p; repaint(); }, null); }
        void select(boolean s) { on = s; double f0 = sel; tween(0, 260, p -> { sel = f0 + ((s ? 1 : 0) - f0) * p; repaint(); }, null); }
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create(); aa(g);
            g.setColor(T.mix(T.mix(T.card, T.bg, hv), T.pri, sel)); g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.setFont(getFont()); g.setColor(T.mix(T.mute, T.on, sel));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), 14 + (int) (hv * 4), (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    static void buildApp(boolean slide) {
        navs.clear();
        JPanel root = new JPanel(new BorderLayout()); root.setBackground(T.bg);
        JPanel side = new JPanel() {
            protected void paintComponent(Graphics g) { g.setColor(T.card); g.fillRect(0, 0, getWidth(), getHeight()); g.setColor(T.line); g.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight()); }
        };
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS)); side.setBorder(BorderFactory.createEmptyBorder(18, 14, 14, 14)); side.setPreferredSize(new Dimension(220, 0));
        JLabel brand = L("IIUC Campus", 20, true, T.pri); brand.setAlignmentX(0f);
        JLabel who = mute(cur.name + " - " + R); who.setAlignmentX(0f);
        side.add(brand); side.add(Box.createVerticalStrut(4)); side.add(who); side.add(Box.createVerticalStrut(18));
        for (String t : TABS.get(R)) {
            NavBtn b = new NavBtn(t); navs.add(b); b.addActionListener(e -> { edS = edP = null; edR = -1; tab = t; show(true); });
            side.add(b); side.add(Box.createVerticalStrut(4));
        }
        JPanel main = new JPanel(new BorderLayout()); main.setOpaque(false); main.setBorder(BorderFactory.createEmptyBorder(20, 26, 0, 26));
        titleL = L("", 30, true, T.ink);
        JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false); top.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        top.add(titleL, BorderLayout.WEST);
        top.add(flow(new Btn("Toggle theme", () -> { BufferedImage o = snap(); T.dark = !T.dark; T.apply(); buildApp(false); if (o != null) overlay.run(o, 2); }).ghost(),
                new Btn("Sign out", () -> { fired.clear(); notes.clear(); if (remTimer != null) remTimer.stop(); cur = null; swapContent(new LoginPanel(), 1); }).ghost()), BorderLayout.EAST);
        sp = new JScrollPane(); sp.setBorder(null); sp.setOpaque(false); sp.getViewport().setOpaque(false); sp.getVerticalScrollBar().setUnitIncrement(24);
        sp.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        main.add(top, BorderLayout.NORTH); main.add(sp);
        root.add(side, BorderLayout.WEST); root.add(main);
        BufferedImage old = slide ? snap() : null;
        F.setContentPane(root); F.validate();
        show(true);
        if (old != null) overlay.run(old, 0);
    }
    static void show(boolean animate) {
        titleL.setText(tab);
        String[] ts = TABS.get(R);
        for (int i = 0; i < ts.length; i++) if (navs.get(i).on != ts[i].equals(tab)) navs.get(i).select(ts[i].equals(tab));
        Point pos = animate ? new Point(0, 0) : sp.getViewport().getViewPosition();
        boolean prev = ANIM; ANIM = animate;
        curPage = buildPage();
        ANIM = prev;
        sp.setViewportView(curPage);
        SwingUtilities.invokeLater(() -> sp.getViewport().setViewPosition(pos));
    }
    static void refresh() { show(false); }

    static Page buildPage() {
        switch (R + "/" + tab) {
            case "Student/Dashboard": return stuDash();
            case "Student/Routine": return stuRoutine();
            case "Student/Marks": return stuMarks();
            case "Student/Documents": return stuDocs();
            case "Student/Submissions": return stuSubs();
            case "Student/Wallet": case "Professor/Wallet": return wallet();
            case "Professor/Dashboard": return profDash();
            case "Professor/Courses": return profCourses();
            case "Professor/Routine": return profRoutine();
            case "Professor/Students": return profStudents();
            case "Professor/Marks": return profMarks();
            case "Professor/Documents": return profDocs();
            case "Professor/CT schedule": return profCt();
            case "Professor/Submissions": return profSubs();
            case "Admin/Overview": return adminOverview();
            case "Admin/Students": return adminAccts(true);
            case "Admin/Professors": return adminAccts(false);
            case "Admin/Departments": return adminDepts();
            case "Admin/Courses": return adminCourses();
            case "Admin/Routine": return adminRoutine();
            default: return adminCt();
        }
    }

    // ===================== REMINDERS (20 minutes before class) =====================
    static Timer remTimer;
    static void startReminders() {
        if (remTimer != null) remTimer.stop();
        remTimer = new Timer(15000, e -> checkReminders()); remTimer.setInitialDelay(1500); remTimer.start();
    }
    static void checkReminders() {
        if (cur == null || R.equals("Admin")) return;
        Set<String> codes = myCourses().stream().map(c -> c.code).collect(Collectors.toSet());
        int nm = nowMin();
        for (Cls r : db.routine) {
            if (!codes.contains(r.course) || !r.day.equals(today())) continue;
            int diff = mins(r.time) - nm; String k = r.id + r.time + LocalDate.now();
            if (diff > 0 && diff <= 20 && fired.add(k)) {
                String t = "Reminder: you have a class in " + r.room + " for " + clc(r.course) + ". It starts in " + diff + " minutes.";
                notes.add(0, t); toast(t);
                if (tab.equals("Dashboard") || tab.equals("Courses")) refresh();
            }
        }
    }

    // ===================== COMMON HELPERS =====================
    static List<Course> myCourses() {
        return db.courses.stream().filter(c -> R.equals("Student") ? c.students.contains(cur.id) : c.prof.equals(cur.id)).collect(Collectors.toList());
    }
    static Course selCourse(List<Course> l) {
        for (Course c : l) if (c.code.equals(selCode)) return c;
        selCode = l.get(0).code; return l.get(0);
    }
    static Combo courseCombo(List<Course> l, Course sel) {
        Combo c = cb(l.stream().map(IIUCSmartCampus::cl).collect(Collectors.toList()), cl(sel));
        c.addActionListener(e -> { selCode = codeOf(c.getSelectedItem()); refresh(); });
        return c;
    }
    static List<Ct> schedOf(String code) {
        Map<Integer, Ct> m = new TreeMap<>();
        db.sched.stream().filter(x -> x.course.equals(code)).sorted(Comparator.comparing(x -> x.date)).forEach(x -> m.putIfAbsent(x.no, x));
        return new ArrayList<>(m.values());
    }
    static File pickOpen() {
        JFileChooser fc = new JFileChooser();
        return fc.showOpenDialog(F) == JFileChooser.APPROVE_OPTION ? fc.getSelectedFile() : null;
    }
    static byte[] read(File f) {
        try { if (f.length() > 8L * 1048576) { bad("Files must be under 8 MB in this demo."); return null; } return Files.readAllBytes(f.toPath()); }
        catch (IOException e) { bad("Could not read that file."); return null; }
    }
    static void download(String name, byte[] data) {
        JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new File(name));
        if (fc.showSaveDialog(F) != JFileChooser.APPROVE_OPTION) return;
        try { Files.write(fc.getSelectedFile().toPath(), data); toast("Saved " + fc.getSelectedFile().getName()); } catch (IOException e) { bad("Download was not saved."); }
    }
    static void done(String msg) { persist(); refresh(); if (msg != null) toast(msg); }
    static Page empty(String m) { Page p = new Page(); p.add2(mute(m)); return p; }
    static Card tableCard(String title, String[] heads, double[] w, List<Object[]> rows) {
        Card c = new Card(); if (title != null) c.put(h(title)); return c.put(table(heads, w, rows));
    }

    // ===================== STUDENT PANEL =====================
    static Page stuDash() {
        Page p = new Page(); Acct s = cur;
        Set<String> codes = myCourses().stream().map(c -> c.code).collect(Collectors.toSet());
        int nm = nowMin();
        List<Cls> td = db.routine.stream().filter(r -> codes.contains(r.course) && r.day.equals(today())).sorted(IIUCSmartCampus::cmpCls).collect(Collectors.toList());
        Cls nx = td.stream().filter(r -> mins(r.time) >= nm).findFirst().orElse(null);
        int sum = 0, n = 0;
        for (String c : codes) for (int v : ctRow(c, s.id)) if (v >= 0) { sum += v; n++; }
        int avg = n == 0 ? 0 : Math.round(sum * 100f / (n * 20));
        p.add2(new IdCard(s));
        Card c1 = new Card().put(h("Next class"));
        if (nx == null) c1.put(mute("No more classes today."));
        else c1.put(L(nx.time, 34, true, T.ink), L(clc(nx.course), 14, false, T.ink), mute(nx.room + " - in " + (mins(nx.time) - nm) + " min. A reminder arrives 20 minutes before."));
        Ring ring = new Ring(avg, T.acc, "%"); ring.setAlignmentX(0f);
        p.add2(cols(c1, new Card().put(h("CT average"), ring, mute("Average of your CT marks"))));
        Card today = new Card().put(h("Today (" + today() + ")"));
        for (Cls r : td) today.put(li(clc(r.course), r.time + " - " + r.room));
        if (td.isEmpty()) today.put(mute("No classes today."));
        p.add2(today);
        Card ct = new Card().put(h("CT exam schedule"));
        List<Ct> sc = db.sched.stream().filter(x -> x.pub && codes.contains(x.course)).sorted(Comparator.comparing(x -> x.date)).collect(Collectors.toList());
        for (Ct x : sc) ct.put(li("CT " + x.no + ": " + clc(x.course), x.date + " at " + x.time + (x.room == null || x.room.isEmpty() ? "" : ", " + x.room)));
        if (sc.isEmpty()) ct.put(mute("Your professors have not published a CT date yet."));
        p.add2(ct);
        Card rem = new Card().put(h("Reminders"));
        for (String t : notes) rem.put(li(t, null));
        if (notes.isEmpty()) rem.put(mute("Class reminders appear here 20 minutes before each class."));
        p.add2(rem);
        return p;
    }
    static Page stuRoutine() {
        Page p = new Page(); Set<String> codes = myCourses().stream().map(c -> c.code).collect(Collectors.toSet());
        List<Object[]> rows = new ArrayList<>();
        db.routine.stream().filter(r -> codes.contains(r.course)).sorted(IIUCSmartCampus::cmpCls)
                .forEach(r -> rows.add(new Object[]{r.day, r.time, clc(r.course), r.room, profName(crs(r.course).prof)}));
        p.add2(tableCard(null, new String[]{"Day", "Time", "Course", "Room", "Professor"}, new double[]{1, 1, 4, 2, 3}, rows));
        return p;
    }
    static Page stuMarks() {
        Page p = new Page(); List<Course> cs = myCourses();
        if (cs.isEmpty()) return empty("You are not assigned to any course yet.");
        for (Course c : cs) {
            int[] m = ctRow(c.code, cur.id); Card card = new Card().put(h(cl(c)));
            for (int i = 0; i < 3; i++) {
                final int no = i + 1;
                if (m[i] >= 0 || db.sched.stream().anyMatch(x -> x.pub && x.course.equals(c.code) && x.no == no)) card.put(barRow("CT " + no, m[i], 20));
            }
            Integer a = db.asg.getOrDefault(c.code, Map.of()).get(cur.id);
            card.put(barRow("Assignment", a == null ? -1 : a, 10));
            p.add2(card);
        }
        return p;
    }
    static Page stuDocs() {
        Page p = new Page(); Set<String> codes = myCourses().stream().map(c -> c.code).collect(Collectors.toSet());
        List<Object[]> rows = new ArrayList<>();
        for (Doc d : db.docs) if (d.shared && codes.contains(d.course))
            rows.add(new Object[]{d.name, d.course, profName(d.by), size(d.data.length), new Btn("Download", () -> download(d.name, d.data)).small()});
        p.add2(tableCard(null, new String[]{"File", "Course", "From", "Size", ""}, new double[]{4, 2, 3, 1, 2}, rows));
        return p;
    }
    static Page stuSubs() {
        Page p = new Page(); File[] picked = new File[1];
        List<Course> cs = myCourses().stream().filter(c -> prof(c.prof) != null).collect(Collectors.toList());
        List<String> pids = cs.stream().map(c -> c.prof).distinct().collect(Collectors.toList());
        Card form = new Card().put(h("Submit a file to a professor"));
        if (pids.isEmpty()) form.put(mute("You have no course with an assigned professor yet."));
        else {
            if (!pids.contains(selProf)) selProf = pids.get(0);
            Combo pc = cb(pids.stream().map(x -> prof(x).name + " (" + x + ")").collect(Collectors.toList()), prof(selProf).name + " (" + selProf + ")");
            pc.addActionListener(e -> { selProf = inParens(pc.getSelectedItem()); refresh(); });
            Combo cc = cb(cs.stream().filter(c -> c.prof.equals(selProf)).map(IIUCSmartCampus::cl).collect(Collectors.toList()), null);
            Combo tc = cb(List.of("Assignment", "Other document"), "Assignment");
            JLabel fl = mute("No file chosen");
            Btn pick = new Btn("Choose file", () -> { File x = pickOpen(); if (x != null) { picked[0] = x; fl.setText(x.getName()); } }).ghost();
            Btn go = new Btn("Submit", () -> {
                if (picked[0] == null) { bad("Choose a file first."); return; }
                byte[] data = read(picked[0]); if (data == null) return;
                Sub s = new Sub(); s.id = db.uid++; s.course = codeOf(cc.getSelectedItem()); s.prof = selProf; s.reg = cur.id; s.type = (String) tc.getSelectedItem();
                s.name = picked[0].getName(); s.data = data; s.date = now(); db.subs.add(s);
                done("Submitted " + s.name + " to " + profName(selProf));
            });
            form.put(grid(3, lab("Professor", pc), lab("Course", cc), lab("Type", tc)), flow(pick, fl, go));
        }
        p.add2(form);
        List<Object[]> rows = new ArrayList<>();
        db.subs.stream().filter(s -> s.reg.equals(cur.id)).sorted((a, b) -> b.date.compareTo(a.date))
                .forEach(s -> rows.add(new Object[]{s.name, s.type, s.course, profName(s.prof), s.date, new Btn("Download", () -> download(s.name, s.data)).small()}));
        p.add2(tableCard("Your submissions", new String[]{"File", "Type", "Course", "Professor", "Submitted", ""}, new double[]{3, 2, 2, 3, 3, 2}, rows));
        return p;
    }
    static Page wallet() {
        Page p = new Page(); p.add2(new IdCard(cur));
        List<Object[]> rows = new ArrayList<>();
        for (Tx t : cur.tx) rows.add(new Object[]{t.label, t.date, L((t.amt > 0 ? "+Tk " : "-Tk ") + Math.abs(t.amt), 14, true, t.amt > 0 ? T.pri : T.bad)});
        p.add2(tableCard("Transaction history", new String[]{"Description", "Date", "Amount"}, new double[]{5, 3, 2}, rows));
        return p;
    }

    // ===================== PROFESSOR PANEL =====================
    static Page profDash() {
        Page p = new Page(); List<Course> cs = myCourses(); Set<String> codes = cs.stream().map(c -> c.code).collect(Collectors.toSet());
        int nm = nowMin(), dow = LocalDate.now().getDayOfWeek().getValue() % 7;
        Cls nx = null; int off = 0; String nday = "";
        for (int o = 0; o < 7 && nx == null; o++) {
            String day = DAYS[(dow + o) % 7]; final int oo = o;
            nx = db.routine.stream().filter(x -> codes.contains(x.course) && x.day.equals(day) && (oo > 0 || mins(x.time) >= nm)).sorted(IIUCSmartCampus::cmpCls).findFirst().orElse(null);
            if (nx != null) { off = o; nday = day; }
        }
        String td = isoToday();
        List<Ct> ctT = db.sched.stream().filter(x -> codes.contains(x.course) && x.date.equals(td)).sorted(Comparator.comparing(x -> x.time)).collect(Collectors.toList());
        List<Ct> up = db.sched.stream().filter(x -> codes.contains(x.course) && x.date.compareTo(td) > 0).sorted(Comparator.comparing(x -> x.date)).limit(3).collect(Collectors.toList());
        List<Sub> subs = db.subs.stream().filter(x -> codes.contains(x.course)).sorted((a, b) -> b.date.compareTo(a.date)).collect(Collectors.toList());
        long todayN = db.routine.stream().filter(x -> codes.contains(x.course) && x.day.equals(today())).count();
        p.add2(cols(stat(cs.size(), "Assigned courses"), stat((int) todayN, "Classes today"), stat(subs.size(), "Student submissions")));
        Card c1 = new Card().put(h("Next class"));
        if (nx == null) c1.put(mute("No upcoming class."));
        else c1.put(L(nx.time, 34, true, T.ink), L(clc(nx.course), 14, false, T.ink), mute(nx.room + " - " + (off == 0 ? "today, in " + (mins(nx.time) - nm) + " min" : off == 1 ? "tomorrow" : nday)));
        Card c2 = new Card().put(h("CT today"));
        for (Ct x : ctT) c2.put(li("CT " + x.no + ": " + clc(x.course), x.time + ", " + (x.room == null || x.room.isEmpty() ? "room not set" : x.room)));
        if (ctT.isEmpty()) c2.put(mute("No CT today."));
        if (!up.isEmpty()) { c2.put(mute("Coming up")); for (Ct x : up) c2.put(li("CT " + x.no + ": " + x.course, x.date + " at " + x.time + (x.room == null || x.room.isEmpty() ? "" : ", " + x.room))); }
        p.add2(cols(c1, c2));
        Card sc = new Card().put(h("Latest student submissions"));
        for (Sub s : subs.stream().limit(6).collect(Collectors.toList())) {
            Acct st = stu(s.reg); JPanel r = new JPanel(new BorderLayout(10, 0)); r.setOpaque(false);
            r.add(L((st == null ? s.reg : st.name) + " (" + s.reg + ") submitted " + s.type.toLowerCase() + " for " + s.course + "  -  " + s.name + ", " + s.date, 14, false, T.ink), BorderLayout.WEST);
            r.add(new Btn("Download", () -> download(s.name, s.data)).small(), BorderLayout.EAST);
            r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40)); sc.put(r);
        }
        if (subs.isEmpty()) sc.put(mute("No student has submitted anything yet."));
        p.add2(sc);
        Card rem = new Card().put(h("Class reminders"));
        for (String t : notes) rem.put(li(t, null));
        if (notes.isEmpty()) rem.put(mute("A reminder appears here 20 minutes before each of your classes."));
        p.add2(rem);
        return p;
    }
    static Card stat(int n, String label) { return new Card().put(new Count(n, 34, T.ink, ""), mute(label)); }
    static Page profCourses() {
        Page p = new Page(); List<Course> cs = myCourses();
        if (cs.isEmpty()) return empty("No course assigned yet. Ask the admin.");
        List<JComponent> cards = new ArrayList<>();
        for (Course c : cs) cards.add(new Card().put(h(c.code), L(c.title, 14, false, T.ink), mute(c.dept + " - " + c.sem + " semester"), new Count(c.students.size(), 26, T.pri, "") , mute("students")));
        while (cards.size() % 2 != 0) { JPanel e = new JPanel(); e.setOpaque(false); cards.add(e); }
        for (int i = 0; i < cards.size(); i += 2) p.add2(cols(cards.get(i), cards.get(i + 1)));
        Card rem = new Card().put(h("Class reminders"));
        for (String t : notes) rem.put(li(t, null));
        if (notes.isEmpty()) rem.put(mute("A reminder appears here 20 minutes before each of your classes."));
        p.add2(rem);
        return p;
    }
    static Page profRoutine() {
        Page p = new Page(); Set<String> codes = myCourses().stream().map(c -> c.code).collect(Collectors.toSet());
        List<Object[]> rows = new ArrayList<>();
        db.routine.stream().filter(r -> codes.contains(r.course)).sorted(IIUCSmartCampus::cmpCls).forEach(r -> rows.add(new Object[]{r.day, r.time, clc(r.course), crs(r.course).sem, r.room}));
        p.add2(tableCard(null, new String[]{"Day", "Time", "Course", "Semester", "Room"}, new double[]{1, 1, 4, 1, 2}, rows)); return p;
    }
    static Page profStudents() {
        List<Course> l = myCourses(); if (l.isEmpty()) return empty("No course assigned yet.");
        Page p = new Page(); Course c = selCourse(l);
        List<Object[]> rows = new ArrayList<>();
        for (String r : c.students) { Acct s = stu(r); if (s != null) rows.add(new Object[]{s.id, s.name, s.dept, s.sem}); }
        p.add2(new Card().put(courseCombo(l, c), mute(c.sem + " semester - " + c.students.size() + " students"), table(new String[]{"Reg. no.", "Name", "Department", "Semester"}, new double[]{2, 4, 2, 2}, rows)));
        return p;
    }
    static Integer parseMark(JTextField f, int max) {
        String t = f.getText().trim(); if (t.isEmpty()) return null;
        try { int v = Integer.parseInt(t); return v < 0 || v > max ? -1 : v; } catch (Exception e) { return -1; }
    }
    static Page profMarks() {
        List<Course> l = myCourses(); if (l.isEmpty()) return empty("No course assigned yet.");
        Page p = new Page(); Course c = selCourse(l); List<Ct> sc = schedOf(c.code); boolean has = !sc.isEmpty();
        if (has && sc.stream().noneMatch(x -> x.no == selCt)) selCt = sc.get(0).no;
        Map<String, JTextField> ctF = new LinkedHashMap<>(), asF = new LinkedHashMap<>();
        Combo ctc = has ? cb(sc.stream().map(x -> "CT " + x.no).collect(Collectors.toList()), "CT " + selCt) : null;
        if (ctc != null) ctc.addActionListener(e -> { selCt = Integer.parseInt(((String) ctc.getSelectedItem()).substring(3)); refresh(); });
        final int ctNo = selCt;
        Btn save = new Btn("Save marks", () -> {
            Map<String, Integer> ctv = new LinkedHashMap<>(), asv = new LinkedHashMap<>();
            for (var e : ctF.entrySet()) { Integer v = parseMark(e.getValue(), 20); if (v != null && v < 0) { bad("CT marks must be whole numbers from 0 to 20."); return; } if (v != null) ctv.put(e.getKey(), v); }
            for (var e : asF.entrySet()) { Integer v = parseMark(e.getValue(), 10); if (v != null && v < 0) { bad("Assignment marks must be whole numbers from 0 to 10."); return; } if (v != null) asv.put(e.getKey(), v); }
            ctv.forEach((reg, v) -> setCt(db, c.code, reg, ctNo, v));
            asv.forEach((reg, v) -> db.asg.computeIfAbsent(c.code, k -> new HashMap<>()).put(reg, v));
            done("Marks saved (" + (ctv.size() + asv.size()) + " entries)");
        });
        Card top = new Card().put(flow(courseCombo(l, c), ctc == null ? new JLabel() : ctc, save));
        if (has) {
            JPanel chips = flow(); for (Ct x : sc) { Chip ch = new Chip("CT " + x.no + ": " + x.date + " at " + x.time + (x.room == null || x.room.isEmpty() ? "" : ", " + x.room), x.no == selCt, null); ch.setEnabled(false); chips.add(ch); }
            top.put(chips, mute("CT marks are out of 20 and assignment marks are out of 10. Saving a changed mark updates it."));
        } else top.put(mute("No CT is scheduled for this course, so CT marks are hidden. Set a CT date in CT schedule first. You can still enter assignment marks below."));
        List<Object[]> rows = new ArrayList<>();
        for (String reg : c.students) {
            Acct s = stu(reg); if (s == null) continue; int[] m = ctRow(c.code, reg);
            Integer a = db.asg.getOrDefault(c.code, Map.of()).get(reg);
            JTextField af = tf(a == null ? "" : String.valueOf(a)); asF.put(reg, af);
            List<Object> cells = new ArrayList<>(List.of(s.id, s.name));
            if (has) {
                JTextField cf = tf(m[ctNo - 1] < 0 ? "" : String.valueOf(m[ctNo - 1])); ctF.put(reg, cf); cells.add(cf);
                cells.add(sc.stream().map(x -> "CT " + x.no + ": " + (m[x.no - 1] < 0 ? "-" : m[x.no - 1])).collect(Collectors.joining(" / ")));
            }
            cells.add(af); rows.add(cells.toArray());
        }
        String[] heads = has ? new String[]{"Reg. no.", "Name", "CT " + ctNo + " (0-20)", "Scheduled CTs", "Assignment (0-10)"} : new String[]{"Reg. no.", "Name", "Assignment (0-10)"};
        double[] w = has ? new double[]{2, 3, 2, 4, 2} : new double[]{2, 4, 2};
        p.add2(top); p.add2(new Card().put(table(heads, w, rows)));
        return p;
    }
    static Page profDocs() {
        List<Course> l = myCourses(); Page p = new Page(); File[] picked = new File[1];
        Card form = new Card().put(h("Upload a document"));
        if (l.isEmpty()) form.put(mute("No course assigned yet."));
        else {
            Combo cc = cb(l.stream().map(c -> cl(c) + " (" + c.sem + ")").collect(Collectors.toList()), null);
            JLabel fl = mute("No file chosen");
            JCheckBox share = new JCheckBox("Share with students now", true); share.setOpaque(false); share.setForeground(T.ink); share.setFont(f(13, false));
            Btn pick = new Btn("Choose PDF, notes or slides", () -> { File x = pickOpen(); if (x != null) { picked[0] = x; fl.setText(x.getName()); } }).ghost();
            Btn up = new Btn("Upload", () -> {
                if (picked[0] == null) { bad("Choose a file first."); return; }
                byte[] data = read(picked[0]); if (data == null) return;
                Doc d = new Doc(); d.id = db.uid++; d.course = codeOf(cc.getSelectedItem()); d.name = picked[0].getName(); d.data = data; d.shared = share.isSelected(); d.by = cur.id; d.date = now();
                db.docs.add(0, d); done("Uploaded " + d.name);
            });
            form.put(lab("Course", cc), flow(pick, fl), flow(share, up));
        }
        p.add2(form);
        Set<String> codes = l.stream().map(c -> c.code).collect(Collectors.toSet());
        List<Object[]> rows = new ArrayList<>();
        for (Doc d : db.docs) if (codes.contains(d.course)) {
            Btn sh = new Btn(d.shared ? "Unshare" : "Share", () -> { d.shared = !d.shared; done(d.shared ? "Shared with students of " + d.course : "Document is now private"); }).ghost().small();
            rows.add(new Object[]{d.name, d.course, crs(d.course).sem, size(d.data.length), L(d.shared ? "Shared" : "Private", 13, true, d.shared ? T.pri : T.mute), flow(sh, new Btn("Download", () -> download(d.name, d.data)).small())});
        }
        p.add2(tableCard("Your documents", new String[]{"File", "Course", "Semester", "Size", "Visible to students", ""}, new double[]{3, 2, 1, 1, 2, 4}, rows));
        return p;
    }
    static boolean validTime(String t) { return t.matches("([01]\\d|2[0-3]):[0-5]\\d"); }
    static boolean validDate(String t) { try { LocalDate.parse(t); return true; } catch (Exception e) { return false; } }
    static Page profCt() {
        List<Course> l = myCourses(); Page p = new Page();
        Card form = new Card().put(h("Set a CT exam date"));
        if (l.isEmpty()) form.put(mute("No course assigned yet."));
        else {
            Combo cc = cb(l.stream().map(c -> cl(c) + " (" + c.sem + ")").collect(Collectors.toList()), null);
            Combo no = cb(List.of("1", "2", "3"), "1"); JTextField d = tf(LocalDate.now().plusDays(1).toString()), t = tf("10:00");
            Combo room = cb(rooms(), null);
            Btn save = new Btn("Save and show to students", () -> {
                if (!validDate(d.getText().trim())) { bad("Enter the date as yyyy-mm-dd."); return; }
                if (!validTime(t.getText().trim())) { bad("Enter the time as HH:mm, for example 10:00."); return; }
                db.sched.add(ctEntry(db, codeOf(cc.getSelectedItem()), Integer.parseInt((String) no.getSelectedItem()), d.getText().trim(), t.getText().trim(), (String) room.getSelectedItem(), true));
                done("CT saved. Students can now see it on their dashboard.");
            });
            form.put(grid(3, lab("Course", cc), lab("CT number", no), lab("Date (yyyy-mm-dd)", d)), grid(3, lab("Time (HH:mm)", t), lab("Room", room), lab(" ", new JLabel())), flow(save));
        }
        p.add2(form);
        Set<String> codes = l.stream().map(c -> c.code).collect(Collectors.toSet());
        List<Object[]> rows = new ArrayList<>();
        db.sched.stream().filter(x -> codes.contains(x.course)).sorted(Comparator.comparing(x -> x.date)).forEach(x -> rows.add(new Object[]{x.course, x.no, x.date, x.time, x.room == null ? "-" : x.room,
                L(x.pub ? "Visible" : "Hidden", 13, true, x.pub ? T.pri : T.mute),
                flow(new Btn(x.pub ? "Hide" : "Show", () -> { x.pub = !x.pub; done(x.pub ? "Visible on student dashboards" : "Hidden from students"); }).ghost().small(),
                        new Btn("Remove", () -> { db.sched.remove(x); done("CT schedule removed"); }).danger().small())}));
        p.add2(tableCard("Your CT schedule", new String[]{"Course", "CT", "Date", "Time", "Room", "Student dashboard", ""}, new double[]{2, 1, 2, 1, 2, 2, 4}, rows));
        return p;
    }
    static List<String> rooms() {
        LinkedHashSet<String> s = new LinkedHashSet<>(db.rooms); db.routine.forEach(r -> s.add(r.room)); return new ArrayList<>(s);
    }
    static Page profSubs() {
        List<Course> l = myCourses(); if (l.isEmpty()) return empty("No course assigned yet.");
        Page p = new Page(); Course c = selCourse(l);
        List<Sub> subs = db.subs.stream().filter(x -> x.course.equals(c.code)).collect(Collectors.toList());
        List<Acct> sts = c.students.stream().map(IIUCSmartCampus::stu).filter(Objects::nonNull).collect(Collectors.toList());
        long n = sts.stream().filter(s -> subs.stream().anyMatch(x -> x.reg.equals(s.id))).count();
        List<Object[]> rows = new ArrayList<>();
        for (Acct s : sts) {
            List<Sub> f = subs.stream().filter(x -> x.reg.equals(s.id)).sorted((a, b) -> b.date.compareTo(a.date)).collect(Collectors.toList());
            JPanel files = new JPanel(); files.setLayout(new BoxLayout(files, BoxLayout.Y_AXIS)); files.setOpaque(false);
            for (Sub x : f) { JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2)); r.setOpaque(false); r.add(L(x.name + "  (" + x.type + ", " + x.date + ")", 13, false, T.ink)); r.add(new Btn("Download", () -> download(x.name, x.data)).small()); files.add(r); }
            if (f.isEmpty()) files.add(mute("-"));
            rows.add(new Object[]{s.id, s.name, L(f.isEmpty() ? "Not submitted" : "Submitted", 13, true, f.isEmpty() ? T.mute : T.pri), files});
        }
        p.add2(new Card().put(courseCombo(l, c), mute(n + " of " + sts.size() + " students have submitted something."), table(new String[]{"Reg. no.", "Name", "Status", "Files"}, new double[]{2, 3, 2, 8}, rows)));
        return p;
    }

    // ===================== ADMIN PANEL =====================
    static Page adminOverview() {
        Page p = new Page();
        p.add2(cols(stat(db.students.size(), "Students"), stat(db.profs.size(), "Professors"), stat(db.courses.size(), "Courses")));
        p.add2(cols(stat(db.routine.size(), "Weekly classes"), stat((int) db.sched.stream().filter(x -> x.pub).count(), "Published CT exams"), stat(db.rooms.size(), "Rooms")));
        JPanel dc = flow(); db.depts.forEach(d -> dc.add(chipStatic(d, true)));
        JPanel sc = flow(); db.sems.forEach(d -> sc.add(chipStatic(d, false)));
        p.add2(new Card().put(h("Departments"), dc, h("Semesters"), sc));
        return p;
    }
    static Chip chipStatic(String t, boolean on) { Chip c = new Chip(t, on, null); c.setEnabled(false); return c; }
    static Page adminAccts(boolean st) {
        Page p = new Page(); String ed = st ? edS : edP; Acct x = ed == null ? null : (st ? stu(ed) : prof(ed));
        JTextField a1 = tf(x == null ? "" : x.id), a2 = tf(x == null ? "" : x.name), a3 = tf(x == null ? "" : x.pw); a1.setEditable(x == null);
        Combo d = cb(db.depts, x == null ? null : x.dept), s = st ? cb(db.sems, x == null ? null : x.sem) : null;
        Btn save = new Btn(x == null ? "Create" : "Update", () -> {
            String id = st ? a1.getText().trim().toUpperCase() : a1.getText().trim(), n = a2.getText().trim(), pw = a3.getText().trim();
            if (id.isEmpty() || n.isEmpty() || pw.isEmpty()) { bad("Fill in the ID, name and password."); return; }
            Acct a = x;
            if (a == null) {
                if (stu(id) != null || prof(id) != null) { bad("This ID already exists."); return; }
                a = new Acct(); a.id = id; (st ? db.students : db.profs).add(a);
            }
            a.name = n; a.pw = pw; a.dept = (String) d.getSelectedItem(); if (st) a.sem = (String) s.getSelectedItem();
            if (st) edS = null; else edP = null;
            done((st ? "Student" : "Professor") + " account saved");
        });
        List<JComponent> fs = new ArrayList<>(List.of(lab(st ? "Registration number" : "Faculty ID", a1), lab("Full name", a2), lab("Password", a3), lab("Department", d)));
        if (st) fs.add(lab("Semester", s));
        p.add2(new Card().put(h((x == null ? "Create " : "Edit ") + (st ? "student" : "professor") + " account"), grid(3, fs.toArray(new JComponent[0])), flow(save)));
        List<Object[]> rows = new ArrayList<>();
        for (Acct a : (st ? db.students : db.profs)) {
            Btn ed1 = new Btn("Edit", () -> { if (st) edS = a.id; else edP = a.id; refresh(); }).ghost().small();
            Btn del = new Btn("Delete", () -> {
                if (st) { db.students.remove(a); db.courses.forEach(c -> c.students.remove(a.id)); } else { db.profs.remove(a); db.courses.forEach(c -> { if (c.prof.equals(a.id)) c.prof = ""; }); }
                done((st ? "Student" : "Professor") + " removed");
            }).danger().small();
            rows.add(st ? new Object[]{a.id, a.name, a.dept, a.sem, flow(ed1, del)}
                    : new Object[]{a.id, a.name, a.dept, db.courses.stream().filter(c -> c.prof.equals(a.id)).map(c -> c.code).collect(Collectors.joining(", ")), flow(ed1, del)});
        }
        p.add2(tableCard(null, st ? new String[]{"Reg. no.", "Name", "Department", "Semester", ""} : new String[]{"Faculty ID", "Name", "Department", "Courses", ""}, new double[]{2, 3, 2, 2, 3}, rows));
        return p;
    }
    static Page adminDepts() {
        Page p = new Page();
        p.add2(listCard("Departments", db.depts));
        p.add2(listCard("Semesters", db.sems));
        return p;
    }
    static Card listCard(String title, List<String> items) {
        Card c = new Card().put(h(title)); JPanel chips = flow();
        for (String it : new ArrayList<>(items)) chips.add(new Btn(it + "  x", () -> { items.remove(it); done(null); }).ghost().small());
        JTextField t = tf(""); t.setPreferredSize(new Dimension(220, 34));
        Btn add = new Btn("Add", () -> { String v = t.getText().trim(); if (v.isEmpty()) return; if (!items.contains(v)) items.add(v); done(title.substring(0, title.length() - 1) + " added"); });
        return c.put(chips, flow(t, add));
    }
    static Page adminCourses() {
        Page p = new Page();
        JTextField cc = tf(""), ct = tf(""); Combo cd = cb(db.depts, null), cs = cb(db.sems, null);
        List<String> pl = new ArrayList<>(); pl.add("Unassigned"); db.profs.forEach(a -> pl.add(a.name + " (" + a.id + ")"));
        Combo cp = cb(pl, "Unassigned");
        Btn create = new Btn("Create", () -> {
            String code = cc.getText().trim().toUpperCase(), t = ct.getText().trim();
            if (code.isEmpty() || t.isEmpty()) { bad("Enter a course code and title."); return; }
            if (crs(code) != null) { bad("This course code already exists."); return; }
            String pid = cp.getSelectedIndex() <= 0 ? "" : inParens(cp.getSelectedItem());
            db.courses.add(course(code, t, (String) cd.getSelectedItem(), (String) cs.getSelectedItem(), pid)); done("Course created");
        });
        p.add2(new Card().put(h("Create a course"), grid(3, lab("Code", cc), lab("Title", ct), lab("Department", cd)), grid(3, lab("Semester", cs), lab("Professor", cp), lab(" ", new JLabel())), flow(create)));
        for (Course c : db.courses) {
            Acct pr = prof(c.prof);
            Combo pc = cb(pl, pr == null ? "Unassigned" : pr.name + " (" + pr.id + ")");
            pc.addActionListener(e -> { c.prof = pc.getSelectedIndex() <= 0 ? "" : inParens(pc.getSelectedItem()); persist(); toast("Professor assigned to " + c.code); });
            List<JComponent> chips = new ArrayList<>();
            for (Acct s : db.students) chips.add(new Chip(s.id + " " + s.name, c.students.contains(s.id), on -> { if (on) { if (!c.students.contains(s.id)) c.students.add(s.id); } else c.students.remove(s.id); persist(); }));
            JPanel head = new JPanel(new BorderLayout()); head.setOpaque(false);
            head.add(h(cl(c) + "   (" + c.dept + " - " + c.sem + ")"), BorderLayout.WEST);
            head.add(new Btn("Delete", () -> {
                db.courses.remove(c); db.routine.removeIf(r -> r.course.equals(c.code)); db.sched.removeIf(r -> r.course.equals(c.code));
                db.docs.removeIf(r -> r.course.equals(c.code)); db.subs.removeIf(r -> r.course.equals(c.code)); done("Course deleted");
            }).danger().small(), BorderLayout.EAST);
            p.add2(new Card().put(head, lab("Professor", pc), mute("Students (tap to assign or remove)"), db.students.isEmpty() ? mute("No students yet.") : grid(3, chips.toArray(new JComponent[0]))));
        }
        return p;
    }
    static Page adminRoutine() {
        Page p = new Page(); Cls x = edR < 0 ? null : db.routine.stream().filter(r -> r.id == edR).findFirst().orElse(null);
        Combo cc = cb(db.courses.stream().map(IIUCSmartCampus::cl).collect(Collectors.toList()), x == null ? null : clc(x.course));
        JTextField tm = tf(x == null ? "09:00" : x.time); Combo room = cb(rooms(), x == null ? null : x.room);
        JPanel dayChips = flow();
        for (String d : DAYS) dayChips.add(new Chip(d, days.contains(d), on -> { if (on) days.add(d); else days.remove(d); }));
        JTextField nr = tf(""); nr.setPreferredSize(new Dimension(200, 34));
        Btn save = new Btn(x == null ? "Add class" : "Update class", () -> {
            if (cc.getItemCount() == 0) { bad("Create a course first."); return; }
            String course = codeOf(cc.getSelectedItem()), time = tm.getText().trim(), rm = (String) room.getSelectedItem();
            if (!validTime(time)) { bad("Enter the time as HH:mm, for example 09:00."); return; }
            if (days.isEmpty()) { bad("Select at least one day."); return; }
            for (String d : days) for (Cls r : db.routine)
                if (x != r && r.room.equals(rm) && r.day.equals(d) && r.time.equals(time) && !r.course.equals(course)) { bad(rm + " is already booked on " + d + " at " + time + "."); return; }
            List<String> ds = new ArrayList<>(days); List<String> rest = ds;
            if (x != null) { x.course = course; x.time = time; x.room = rm; x.day = ds.get(0); rest = ds.subList(1, ds.size()); edR = -1; }
            for (String d : rest) if (db.routine.stream().noneMatch(r -> r.course.equals(course) && r.day.equals(d) && r.time.equals(time))) db.routine.add(cls(db, course, d, time, rm));
            fired.clear(); done("Classes saved for " + String.join(", ", ds));
        });
        Btn addRoom = new Btn("Add room", () -> { String v = nr.getText().trim(); if (v.isEmpty()) { bad("Enter a room name."); return; } if (!db.rooms.contains(v)) db.rooms.add(v); done("Room added"); }).ghost().small();
        p.add2(new Card().put(h(x == null ? "Add weekly classes" : "Update class"), grid(3, lab("Course", cc), lab("Start time (HH:mm)", tm), lab("Room", room)),
                mute("Days of the week (select one or more)"), dayChips, flow(save), flow(nr, addRoom),
                mute("Students and the course professor get a reminder 20 minutes before each class, with the room and subject.")));
        List<Object[]> rows = new ArrayList<>();
        db.routine.stream().sorted(IIUCSmartCampus::cmpCls).forEach(r -> rows.add(new Object[]{r.day, r.time, clc(r.course), crs(r.course) == null ? "-" : profName(crs(r.course).prof), r.room,
                flow(new Btn("Edit", () -> { edR = r.id; days.clear(); days.add(r.day); refresh(); }).ghost().small(), new Btn("Delete", () -> { db.routine.remove(r); done("Class removed"); }).danger().small())}));
        p.add2(tableCard(null, new String[]{"Day", "Time", "Course", "Professor", "Room", ""}, new double[]{1, 1, 4, 3, 2, 3}, rows));
        return p;
    }
    static Page adminCt() {
        Page p = new Page(); List<Object[]> rows = new ArrayList<>();
        db.sched.stream().sorted(Comparator.comparing(x -> x.date)).forEach(x -> rows.add(new Object[]{x.course, x.course == null || crs(x.course) == null ? "-" : profName(crs(x.course).prof), x.no, x.date, x.time, x.room == null ? "-" : x.room,
                L(x.pub ? "Published to students" : "Draft", 13, true, x.pub ? T.pri : T.mute)}));
        p.add2(tableCard(null, new String[]{"Course", "Professor", "CT", "Date", "Time", "Room", "Status"}, new double[]{2, 3, 1, 2, 1, 2, 3}, rows));
        return p;
    }

    // ===================== MAIN =====================
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            T.apply(); db = load();
            F = new JFrame("IIUC Smart Campus"); F.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            F.setSize(1240, 800); F.setMinimumSize(new Dimension(980, 640)); F.setLocationRelativeTo(null);
            overlay.setVisible(false); F.setGlassPane(overlay);
            F.setContentPane(new LoginPanel());
            F.addComponentListener(new ComponentAdapter() { public void componentResized(ComponentEvent e) { layoutToasts(); } });
            F.setVisible(true);
        });
    }
}

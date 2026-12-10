package com.garageflow.ui.components;

import com.garageflow.model.enums.Labeled;
import com.garageflow.util.CurrencyUtils;
import com.garageflow.util.DateUtils;
import java.awt.Color;
import java.awt.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;

/** A sortable, styled table that shows a list of objects. Clicking a header sorts by that column. */
public class EntityTable<T> extends JScrollPane {
    private static final long serialVersionUID = 1L;
    private final List<Column<T>> columns;
    private final List<T> rows = new ArrayList<>();
    private final JTable table = new JTable();
    private final Function<T, Color> rowColor;

    public EntityTable(List<Column<T>> columns) {
        this(columns, null);
    }

    /** @param rowColor optional function giving a text colour for a row, or null for the default */
    public EntityTable(List<Column<T>> columns, Function<T, Color> rowColor) {
        this.columns = List.copyOf(columns);
        this.rowColor = rowColor;
        table.setModel(new Model());
        TableRowSorter<Model> sorter = new TableRowSorter<>((Model) table.getModel());
        table.setRowSorter(sorter);
        table.setRowHeight(32);
        table.setShowGrid(false);
        table.setIntercellSpacing(new java.awt.Dimension(0, 0));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(Theme.SELECTION);
        table.setSelectionForeground(Theme.TEXT);
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        table.setDefaultRenderer(Object.class, new CellRenderer());
        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.BOLD);
        header.setBackground(Theme.HEADER);
        header.setForeground(Theme.MUTED);
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new HeaderRenderer(header.getDefaultRenderer()));
        setViewportView(table);
        setBorder(javax.swing.BorderFactory.createLineBorder(Theme.BORDER));
        getViewport().setBackground(Theme.SURFACE);
    }

    public void setRows(List<T> newRows) {
        T selected = getSelected();
        rows.clear();
        rows.addAll(newRows);
        ((AbstractTableModel) table.getModel()).fireTableDataChanged();
        if (selected != null) {
            int index = rows.indexOf(selected);
            if (index >= 0) {
                int view = table.convertRowIndexToView(index);
                table.getSelectionModel().setSelectionInterval(view, view);
            }
        }
    }

    public int rowCount() {
        return rows.size();
    }

    /** @return the selected object or null */
    public T getSelected() {
        int view = table.getSelectedRow();
        return view < 0 ? null : rows.get(table.convertRowIndexToModel(view));
    }

    public void onSelectionChanged(Consumer<T> listener) {
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                listener.accept(getSelected());
            }
        });
    }

    public void onDoubleClick(Consumer<T> listener) {
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && getSelected() != null) {
                    listener.accept(getSelected());
                }
            }
        });
    }

    public void setColumnWidths(int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    public JTable table() {
        return table;
    }

    /** Table model reading values through the column getters. */
    private final class Model extends AbstractTableModel {
        private static final long serialVersionUID = 1L;

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.size();
        }

        @Override
        public String getColumnName(int column) {
            return columns.get(column).title();
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return columns.get(column).type();
        }

        @Override
        public Object getValueAt(int row, int column) {
            return columns.get(column).getter().apply(rows.get(row));
        }
    }

    /** Formats money, dates, enums and booleans; right-aligns numbers; stripes rows. */
    private final class CellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus,
                int row, int column) {
            String text;
            int align = SwingConstants.LEFT;
            if (value instanceof BigDecimal money) {
                text = CurrencyUtils.format(money);
                align = SwingConstants.RIGHT;
            } else if (value instanceof Number) {
                text = String.valueOf(value);
                align = SwingConstants.RIGHT;
            } else if (value instanceof LocalDate date) {
                text = DateUtils.format(date);
            } else if (value instanceof LocalDateTime dateTime) {
                text = DateUtils.format(dateTime);
            } else if (value instanceof Labeled labeled) {
                text = labeled.label();
            } else if (value instanceof Boolean flag) {
                text = flag ? "Yes" : "No";
            } else {
                text = value == null ? "" : value.toString();
            }
            JLabel label = (JLabel) super.getTableCellRendererComponent(t, text, selected, focus, row, column);
            label.setHorizontalAlignment(align);
            label.setBorder(new EmptyBorder(0, 10, 0, 10));
            label.setFont(Theme.BASE);
            label.setToolTipText(text.length() > 30 ? text : null);
            Color color = Theme.TEXT;
            if (rowColor != null) {
                T item = rows.get(t.convertRowIndexToModel(row));
                Color custom = rowColor.apply(item);
                color = custom == null ? color : custom;
            }
            label.setForeground(color);
            if (!selected) {
                label.setBackground(row % 2 == 0 ? Theme.SURFACE : Theme.STRIPE);
            }
            return label;
        }
    }

    /** Header with padding, delegating to the default renderer so sort arrows keep working. */
    private static final class HeaderRenderer implements javax.swing.table.TableCellRenderer {
        private final javax.swing.table.TableCellRenderer delegate;

        HeaderRenderer(javax.swing.table.TableCellRenderer delegate) {
            this.delegate = delegate;
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus,
                int row, int column) {
            Component component = delegate.getTableCellRendererComponent(t, value, selected, focus, row, column);
            if (component instanceof JLabel label) {
                label.setFont(Theme.BOLD);
                label.setHorizontalAlignment(SwingConstants.LEFT);
                label.setBorder(new EmptyBorder(0, 10, 0, 10));
            }
            return component;
        }
    }
}

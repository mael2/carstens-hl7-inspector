/*
 * HL7 Inspector
 *
 * Copyright © 2000-present Carsten Rambow (hl7inspector.dev@elomagic.de)
 *
 * This file is part of HL7 Inspector.
 *
 * HL7 Inspector is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * HL7 Inspector is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with HL7 Inspector. If not, see <https://www.gnu.org/licenses/>.
 */
package de.elomagic.hl7inspector.configuration.ui;

import com.formdev.flatlaf.FlatClientProperties;

import de.elomagic.hl7inspector.platform.configuration.Configuration;
import de.elomagic.hl7inspector.platform.ui.SimpleDialog;
import de.elomagic.hl7inspector.platform.ui.bindings.FormDialog;
import de.elomagic.hl7inspector.platform.ui.components.AbstractBannerPanel;
import de.elomagic.hl7inspector.platform.ui.themes.IconThemeManager;
import de.elomagic.hl7inspector.platform.utils.LocaleTool;
import de.elomagic.hl7inspector.shared.desktop.SettingsUIDescriptor;

import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.ToolTipManager;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Scope("prototype")
public class OptionsDialog extends FormDialog<Configuration> {

    private final Configuration configuration = Configuration.getInstance();

    private final transient BeanFactory beanFactory;
    private final transient ListableBeanFactory listableBeanFactory;

    private final Map<Class<? extends AbstractBannerPanel<Configuration>>, DefaultMutableTreeNode> classNodesMap = new HashMap<>();

    private JTree tree;
    protected AbstractBannerPanel<Configuration> selectedPanel = null;

    static class GenericTreeCellRenderer extends DefaultTreeCellRenderer {
        @Override
        public java.awt.Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel, boolean expanded, boolean leaf, int row, boolean hasFocus) {
            super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);

            if (value instanceof DefaultMutableTreeNode node && node.getUserObject() instanceof AbstractBannerPanel<?> panel) {
                setText(panel.getTitle());
            }

            if (leaf) {
                setIcon(IconThemeManager.getImageIcon("clear.png"));
            } else {
                setIcon(IconThemeManager.getImageIcon(expanded ? "node-open.png" : "node-close.png"));
            }

            return this;
        }
    }

    public @Autowired OptionsDialog(BeanFactory beanFactory, ListableBeanFactory listableBeanFactory) {
        super(LocaleTool.get("settings"), true);

        this.beanFactory = beanFactory;
        this.listableBeanFactory = listableBeanFactory;
    }

    @PostConstruct
    public void initUI() {
        getBanner().setVisible(false);

        tree = new JTree(createModel()) {
            @Override
            public String getToolTipText(MouseEvent event) {
                TreePath path = getPathForLocation(event.getX(), event.getY());
                if (path != null && path.getLastPathComponent() instanceof DefaultMutableTreeNode node
                        && node.getUserObject() instanceof AbstractBannerPanel<?> panel) {
                    return panel.getDescription();
                }
                return null;
            }
        };
        ToolTipManager.sharedInstance().registerComponent(tree);
        tree.putClientProperty(FlatClientProperties.STYLE, "showCellFocusIndicator:false");
        tree.setRootVisible(false);
        tree.setShowsRootHandles(true);
        tree.setCellRenderer(new GenericTreeCellRenderer());
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.addTreeSelectionListener(e -> {
            TreePath path = e.getNewLeadSelectionPath();
            if (path != null && path.getLastPathComponent() instanceof DefaultMutableTreeNode node) {
                AbstractBannerPanel<Configuration> panel = getPanel(node);
                if (panel != null) {
                    select(panel);
                }
            }
        });
        for (int i = 0; i < tree.getRowCount(); i++) {
            tree.expandRow(i);
        }
        if (tree.getRowCount() > 0) {
            tree.setSelectionRow(0);
        }

        JScrollPane scrollPane = new JScrollPane(tree);
        scrollPane.setPreferredSize(new Dimension(200, 10));

        getContentPane().add(scrollPane, BorderLayout.WEST);


        packToSize(1024, 600);
        center(getOwner());
    }

    private DefaultTreeModel createModel() {
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(null);
        for(Class<? extends AbstractBannerPanel<Configuration>> clazz : getPanelClasses()) {
            addNode(root, clazz);
        }

        DefaultMutableTreeNode toolsNode = classNodesMap.get(ToolsSummaryPanel.class);
        listableBeanFactory
                .getBeansOfType(SettingsUIDescriptor.class)
                .values()
                .stream()
                // TODO Sort by title/name
                //.sorted((d1, d2) -> d1.getComponentClass(). )
                .map(SettingsUIDescriptor::getComponentClass)
                .forEach(c -> addNode(toolsNode, c));

        return new DefaultTreeModel(root);
    }

    private void addNode(DefaultMutableTreeNode root, Class<? extends AbstractBannerPanel<Configuration>> clazz) {
        AbstractBannerPanel<Configuration> p = beanFactory.getBean(clazz);

        DefaultMutableTreeNode node = new DefaultMutableTreeNode(p);
        root.add(node);

        classNodesMap.put(clazz, node);
    }

    @SuppressWarnings("unchecked")
    private AbstractBannerPanel<Configuration> getPanel(DefaultMutableTreeNode node) {
        return node == null ? null : (AbstractBannerPanel<Configuration>) node.getUserObject();
    }

    @EventListener
    public void handleSelectSettingEvent(SelectSettingEvent event) {
        AbstractBannerPanel<Configuration> panel = getPanel(classNodesMap.get(event.getSettingPanelClass()));
        if (panel != null) {
            select(panel);
        }
    }

    private void select(AbstractBannerPanel<Configuration> optionPanel) {
        if(!optionPanel.equals(selectedPanel)) {
            for(int i = 0; i < getContentPane().getComponentCount(); i++) {
                if(getContentPane().getComponent(i) instanceof AbstractBannerPanel) {
                    getContentPane().remove(i);
                }
            }

            selectedPanel = optionPanel;

            getContentPane().add(selectedPanel, BorderLayout.CENTER);
            DefaultMutableTreeNode node = classNodesMap.get(selectedPanel.getClass());
            if (node != null) {
                tree.setSelectionPath(new TreePath(node.getPath()));
            }

            selectedPanel.revalidate();
            selectedPanel.repaint();
        }
    }

    protected List<Class<? extends AbstractBannerPanel<Configuration>>> getPanelClasses() {
        return List.of(
                GeneralOptionPanel.class,
                TreeViewPanel.class,
                EditorViewPanel.class,
                ExternalToolsPanel.class,
                ToolsSummaryPanel.class);
    }

    @Override
    public boolean ask() {
        bindBean(Configuration.getInstance());

        boolean result = super.ask();

        if (result && configuration.isRestartRequired()) {
            SimpleDialog.info(LocaleTool.get("restart_required"));
        }

        return result;
    }

    public void bindBean(@NotNull Configuration bean) {
        classNodesMap.values().forEach(n -> getPanel(n).bindBean(bean));
    }

    public void commit() {
        classNodesMap.values().forEach(n -> getPanel(n).commit());
    }
}

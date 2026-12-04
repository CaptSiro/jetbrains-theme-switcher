package com.captsiro.themeswitch.settings;

import com.captsiro.themeswitch.Phase;
import com.captsiro.themeswitch.PhaseSource;
import com.captsiro.themeswitch.ThemeSwitcher;
import com.captsiro.themeswitch.Themes;
import com.captsiro.themeswitch.location.Location;
import com.captsiro.themeswitch.location.LocationDetector;
import com.captsiro.themeswitch.location.LocationMode;
import com.captsiro.themeswitch.solar.SolarCalculator;
import com.captsiro.themeswitch.system.SystemTheme;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.ui.DocumentAdapter;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.FormBuilder;
import com.intellij.util.ui.UIUtil;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import java.awt.*;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public final class ThemeSwitchConfigurable implements Configurable {
    /**
     * Combo box item. Only the id is persisted, the name is for display
     */
    private record ThemeOption(String id, String name) {
        @Override
        public String toString() {
            return this.name;
        }
    }



    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");



    private JPanel root;
    private JBCheckBox enabled;
    private ComboBox<PhaseSource> phaseSource;
    private ComboBox<LocationMode> locationMode;
    private JBTextField latitude;
    private JBTextField longitude;
    private JButton detect;
    private JBLabel detectStatus;
    private ComboBox<ThemeOption> dayTheme;
    private ComboBox<ThemeOption> nightTheme;
    private JBLabel sunStatus;

    /**
     * Human-readable name of the location currently in the coordinate fields
     */
    private String locationLabel = "";



    @Override
    public String getDisplayName() {
        return "Theme Switch";
    }

    @Override
    public JComponent createComponent() {
        this.enabled = new JBCheckBox("Switch theme automatically");

        this.phaseSource = new ComboBox<>(PhaseSource.values());
        this.phaseSource.addActionListener(event -> {
            this.updateEnabledState();
            this.updateSunStatus();
        });

        this.locationMode = new ComboBox<>(LocationMode.values());
        this.locationMode.addActionListener(event -> this.updateEnabledState());

        this.latitude = new JBTextField(12);
        this.latitude.getEmptyText().setText("e.g. 50.0755 (north is positive)");
        this.longitude = new JBTextField(12);
        this.longitude.getEmptyText().setText("e.g. 14.4378 (east is positive)");

        var coordinatesListener = new DocumentAdapter() {
            @Override
            protected void textChanged(DocumentEvent event) {
                ThemeSwitchConfigurable.this.updateSunStatus();
            }
        };
        this.latitude.getDocument().addDocumentListener(coordinatesListener);
        this.longitude.getDocument().addDocumentListener(coordinatesListener);

        this.detect = new JButton("Detect Now");
        this.detect.addActionListener(event -> this.detectLocation());
        this.detectStatus = new JBLabel();
        this.detectStatus.setComponentStyle(UIUtil.ComponentStyle.SMALL);

        var detectRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        detectRow.add(this.detect);
        detectRow.add(Box.createHorizontalStrut(8));
        detectRow.add(this.detectStatus);

        this.dayTheme = new ComboBox<>();
        this.nightTheme = new ComboBox<>();
        for (var theme : Themes.installed()) {
            var option = new ThemeOption(theme.getId(), theme.getName());
            this.dayTheme.addItem(option);
            this.nightTheme.addItem(option);
        }

        this.sunStatus = new JBLabel();
        this.sunStatus.setForeground(UIUtil.getContextHelpForeground());

        this.root = FormBuilder.createFormBuilder()
            .addComponent(this.enabled)
            .addLabeledComponent("Switch by:", this.phaseSource)
            .addSeparator()
            .addLabeledComponent("Location:", this.locationMode)
            .addLabeledComponent("Latitude:", this.latitude)
            .addLabeledComponent("Longitude:", this.longitude)
            .addComponentToRightColumn(detectRow)
            .addComponentToRightColumn(new JBLabel(
                "Detection uses your public IP address (" + String.join(", ", LocationDetector.PROVIDERS) + ")",
                UIUtil.ComponentStyle.SMALL,
                UIUtil.FontColor.BRIGHTER
            ))
            .addSeparator()
            .addLabeledComponent("Day theme:", this.dayTheme)
            .addLabeledComponent("Night theme:", this.nightTheme)
            .addSeparator()
            .addComponent(this.sunStatus)
            .addComponentFillVertically(new JPanel(), 0)
            .getPanel();

        this.reset();
        return this.root;
    }



    @Override
    public boolean isModified() {
        var data = ThemeSwitchSettings.getInstance().getState();

        return this.enabled.isSelected() != data.enabled
            || this.phaseSource.getSelectedItem() != ThemeSwitchSettings.getInstance().getPhaseSource()
            || this.locationMode.getSelectedItem() != ThemeSwitchSettings.getInstance().getLocationMode()
            || !this.latitude.getText().trim().equals(data.hasLocation ? Location.formatCoordinate(data.latitude) : "")
            || !this.longitude.getText().trim().equals(data.hasLocation ? Location.formatCoordinate(data.longitude) : "")
            || !Objects.equals(selectedId(this.dayTheme), effectiveThemeId(data.dayThemeId, Phase.DAY))
            || !Objects.equals(selectedId(this.nightTheme), effectiveThemeId(data.nightThemeId, Phase.NIGHT));
    }

    @Override
    public void apply() throws ConfigurationException {
        var settings = ThemeSwitchSettings.getInstance();
        var data = settings.getState();
        var source = (PhaseSource) this.phaseSource.getSelectedItem();
        var mode = (LocationMode) this.locationMode.getSelectedItem();
        var location = this.readLocation();

        if (source == PhaseSource.SUN && mode == LocationMode.MANUAL && location == null) {
            throw new ConfigurationException("Latitude and longitude are required when the location is set manually");
        }

        data.enabled = this.enabled.isSelected();
        data.phaseSource = source;
        data.locationMode = mode;
        data.dayThemeId = selectedId(this.dayTheme);
        data.nightThemeId = selectedId(this.nightTheme);
        settings.setLocation(location);

        // Automatic mode without a known location yet - detect it in the background first
        if (source == PhaseSource.SUN && location == null) {
            ThemeSwitcher.getInstance().startUp();
            return;
        }

        ThemeSwitcher.getInstance().restart();
    }

    @Override
    public void reset() {
        var settings = ThemeSwitchSettings.getInstance();
        var data = settings.getState();
        var location = settings.getLocation();

        this.enabled.setSelected(data.enabled);
        this.phaseSource.setSelectedItem(settings.getPhaseSource());
        this.locationMode.setSelectedItem(settings.getLocationMode());
        this.setLocationFields(location);
        this.detectStatus.setText("");

        select(this.dayTheme, effectiveThemeId(data.dayThemeId, Phase.DAY));
        select(this.nightTheme, effectiveThemeId(data.nightThemeId, Phase.NIGHT));

        this.updateEnabledState();
        this.updateSunStatus();
    }

    @Override
    public void disposeUIResources() {
        this.root = null;
    }



    /**
     * @return location from coordinate fields, or null when both are empty
     * @throws ConfigurationException when the fields contain an invalid value
     */
    private Location readLocation() throws ConfigurationException {
        var latitudeText = this.latitude.getText().trim();
        var longitudeText = this.longitude.getText().trim();

        if (latitudeText.isEmpty() && longitudeText.isEmpty()) {
            return null;
        }

        var lat = Location.parseCoordinate(latitudeText);
        var lon = Location.parseCoordinate(longitudeText);

        if (lat == null || lon == null || !Location.isValid(lat, lon)) {
            throw new ConfigurationException("Latitude must be between -90 and 90, longitude between -180 and 180");
        }

        return new Location(lat, lon, this.locationLabel);
    }

    private Location tryReadLocation() {
        try {
            return this.readLocation();
        } catch (ConfigurationException e) {
            return null;
        }
    }

    private void setLocationFields(Location location) {
        if (location == null) {
            this.latitude.setText("");
            this.longitude.setText("");
            this.locationLabel = "";
            return;
        }

        this.latitude.setText(Location.formatCoordinate(location.latitude()));
        this.longitude.setText(Location.formatCoordinate(location.longitude()));
        this.locationLabel = location.label();
    }

    private void detectLocation() {
        this.detect.setEnabled(false);
        this.detectStatus.setForeground(UIUtil.getLabelForeground());
        this.detectStatus.setText("Detecting...");

        var modality = ModalityState.stateForComponent(this.root);

        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            Location location = null;
            String error = null;

            try {
                location = LocationDetector.detect();
            } catch (IOException e) {
                error = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
            }

            var detected = location;
            var failure = error;

            ApplicationManager.getApplication().invokeLater(() -> {
                // Settings dialog was closed in the meantime
                if (this.root == null) {
                    return;
                }

                this.detect.setEnabled(true);

                if (detected == null) {
                    this.detectStatus.setForeground(JBColor.RED);
                    this.detectStatus.setText("Detection failed: " + failure);
                    return;
                }

                this.setLocationFields(detected);
                this.detectStatus.setForeground(UIUtil.getLabelForeground());
                this.detectStatus.setText("Detected " + (detected.label().isEmpty() ? "location" : detected.label()));
            }, modality);
        });
    }

    /**
     * Coordinates are editable only in manual mode, automatic modes just display the detected values. Location
     * is not used at all when following the system preference
     */
    private void updateEnabledState() {
        var usesLocation = this.phaseSource.getSelectedItem() == PhaseSource.SUN;
        var isManual = this.locationMode.getSelectedItem() == LocationMode.MANUAL;

        this.locationMode.setEnabled(usesLocation);
        this.latitude.setEnabled(usesLocation);
        this.longitude.setEnabled(usesLocation);
        this.latitude.setEditable(isManual);
        this.longitude.setEditable(isManual);
        this.detect.setEnabled(usesLocation);
    }

    private void updateSunStatus() {
        if (this.phaseSource.getSelectedItem() == PhaseSource.SYSTEM) {
            this.updateSystemStatus();
            return;
        }

        var location = this.tryReadLocation();

        if (location == null) {
            this.sunStatus.setText("Location is not set yet");
            return;
        }

        var zone = ZoneId.systemDefault();
        var times = SolarCalculator.sunTimes(location, LocalDate.now(zone), zone);
        var phase = SolarCalculator.phase(location, Instant.now());

        this.sunStatus.setText(
            "Today: sunrise " + formatTime(times.sunrise())
                + ", sunset " + formatTime(times.sunset())
                + " (" + zone.getId() + "). It is " + phase.name().toLowerCase() + " now."
        );
    }



    /**
     * Reading the preference may run a command, so it is done off EDT
     */
    private void updateSystemStatus() {
        this.sunStatus.setText("Reading system theme...");

        var modality = ModalityState.stateForComponent(this.root);

        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            var phase = SystemTheme.phase();

            var text = phase == null
                ? "System light / dark preference can not be read on this system"
                : "System is using a " + (phase == Phase.DAY ? "light" : "dark") + " theme now.";

            ApplicationManager.getApplication().invokeLater(() -> {
                // Settings dialog was closed, or the source was changed back in the meantime
                if (this.root == null || this.phaseSource.getSelectedItem() != PhaseSource.SYSTEM) {
                    return;
                }

                this.sunStatus.setText(text);
            }, modality);
        });
    }



    private static String formatTime(LocalTime time) {
        return time == null ? "none" : time.format(TIME_FORMAT);
    }

    private static String effectiveThemeId(String id, Phase phase) {
        var theme = Themes.resolve(id, phase);
        return theme == null ? null : theme.getId();
    }

    private static String selectedId(ComboBox<ThemeOption> comboBox) {
        var option = (ThemeOption) comboBox.getSelectedItem();
        return option == null ? null : option.id();
    }

    private static void select(ComboBox<ThemeOption> comboBox, String id) {
        for (int i = 0; i < comboBox.getItemCount(); i++) {
            if (comboBox.getItemAt(i).id().equals(id)) {
                comboBox.setSelectedIndex(i);
                return;
            }
        }
    }
}

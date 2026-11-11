package fr.exemple.todoplan.servlet;

import fr.exemple.todoplan.exception.DataAccessException;
import fr.exemple.todoplan.exception.ValidationException;
import fr.exemple.todoplan.model.AppSettings;
import fr.exemple.todoplan.model.SessionUser;
import fr.exemple.todoplan.model.Setting;
import fr.exemple.todoplan.model.ThemePreset;
import fr.exemple.todoplan.service.ImageTypes;
import fr.exemple.todoplan.service.Settings;
import fr.exemple.todoplan.util.Logs;
import fr.exemple.todoplan.util.Validation;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Page de paramétrage de l'application (administrateurs uniquement : {@code /admin/*} est réservé
 * au rôle ADMIN par AuthFilter ; le jeton CSRF est vérifié par CsrfFilter).
 *
 * <p>Actions (POST) : {@code save} (tous les réglages d'un coup), {@code preset} (préréglage de
 * couleurs), {@code reset} (retour aux valeurs par défaut), {@code asset-upload} /
 * {@code asset-delete} (logo et icône).</p>
 *
 * <p>Règle d'or : <strong>rien n'est enregistré si une seule valeur est invalide</strong> ; le formulaire
 * est alors réaffiché avec la saisie et le message d'erreur.</p>
 */
@WebServlet(name = "AdminSettingsServlet", urlPatterns = "/admin/settings")
@MultipartConfig(maxFileSize = AdminSettingsServlet.MAX_IMAGE_BYTES, maxRequestSize = 600_000)
public class AdminSettingsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(AdminSettingsServlet.class.getName());

    /** Taille maximale d'une image : 512 Ko. */
    static final int MAX_IMAGE_BYTES = 524_288;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        render(request, response, HttpServletResponse.SC_OK);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = Servlets.user(request);
        String action = request.getParameter("action") == null ? "" : request.getParameter("action");
        try {
            switch (action) {
                case "save" -> save(request, user);
                case "preset" -> applyPreset(request, user);
                case "reset" -> {
                    Settings.resetAll();
                    LOG.info("Réglages réinitialisés par " + Logs.clean(user.getUsername()));
                }
                case "asset-upload" -> uploadAsset(request, user);
                case "asset-delete" -> {
                    String name = assetName(request);
                    Settings.deleteAsset(name);
                    LOG.info("Image supprimée (" + name + ") par " + Logs.clean(user.getUsername()));
                }
                default -> throw new ValidationException("Action inconnue.");
            }
            response.sendRedirect(request.getContextPath() + "/admin/settings?saved=1");
        } catch (ValidationException e) {
            request.setAttribute("error", e.getMessage());
            render(request, response, HttpServletResponse.SC_BAD_REQUEST);
        } catch (DataAccessException e) {
            throw new ServletException("Erreur technique pendant l'enregistrement des réglages", e);
        }
    }

    /** Valide TOUS les champs, puis enregistre en une seule transaction. */
    private void save(HttpServletRequest request, SessionUser user)
            throws ValidationException, DataAccessException {
        AppSettings current = Settings.current();
        Map<String, String> submitted = new LinkedHashMap<>();
        for (Setting setting : Setting.values()) {
            String raw = request.getParameter(setting.getInputName());
            if (setting.getType() == Setting.Type.BOOL) {
                raw = raw == null ? "false" : "true"; // une case décochée n'envoie rien
            } else if (raw == null) {
                raw = current.getValue(setting);       // champ absent : on garde la valeur actuelle
            }
            submitted.put(setting.getKey(), raw);
        }
        // En cas d'erreur, la page réaffiche exactement ce qui a été saisi
        request.setAttribute("form", submitted);

        Map<Setting, String> valid = new EnumMap<>(Setting.class);
        for (Setting setting : Setting.values()) {
            valid.put(setting, setting.validate(submitted.get(setting.getKey())));
        }
        List<String> changed = new ArrayList<>();
        valid.forEach((setting, value) -> {
            if (!value.equals(current.getValue(setting))) {
                changed.add(setting.getKey());
            }
        });
        Settings.save(valid);
        LOG.info("Réglages modifiés par " + Logs.clean(user.getUsername()) + " : " + changed);
    }

    private void applyPreset(HttpServletRequest request, SessionUser user)
            throws ValidationException, DataAccessException {
        ThemePreset preset = Validation.enumValue(ThemePreset.class, request.getParameter("preset"), "Préréglage");
        Settings.save(preset.settingValues());
        LOG.info("Préréglage " + preset + " appliqué par " + Logs.clean(user.getUsername()));
    }

    private void uploadAsset(HttpServletRequest request, SessionUser user)
            throws ServletException, IOException, ValidationException, DataAccessException {
        String name = assetName(request);
        Part part;
        try {
            part = request.getPart("file");
        } catch (IllegalStateException e) {
            throw new ValidationException("Fichier trop volumineux (512 Ko maximum).");
        }
        if (part == null || part.getSize() == 0) {
            throw new ValidationException("Choisissez un fichier image.");
        }
        byte[] data;
        try (InputStream in = part.getInputStream()) {
            data = in.readNBytes(MAX_IMAGE_BYTES + 1);
        }
        if (data.length > MAX_IMAGE_BYTES) {
            throw new ValidationException("Fichier trop volumineux (512 Ko maximum).");
        }
        String contentType = ImageTypes.detect(data);
        if (contentType == null) {
            throw new ValidationException("Format non pris en charge : utilisez PNG, JPEG, GIF, WebP ou ICO.");
        }
        Settings.saveAsset(name, contentType, data);
        LOG.info("Image enregistrée (" + name + ", " + contentType + ", " + data.length + " octets) par "
                + Logs.clean(user.getUsername()));
    }

    /** Nom d'image autorisé : uniquement « logo » ou « favicon ». */
    private static String assetName(HttpServletRequest request) throws ValidationException {
        String name = request.getParameter("asset");
        if ("logo".equals(name) || "favicon".equals(name)) {
            return name;
        }
        throw new ValidationException("Image inconnue.");
    }

    private void render(HttpServletRequest request, HttpServletResponse response, int status)
            throws ServletException, IOException {
        if (request.getAttribute("form") == null) {
            request.setAttribute("form", Settings.current().asFormValues());
        }
        request.setAttribute("current", Settings.current());
        request.setAttribute("groups", Setting.grouped());
        request.setAttribute("presets", ThemePreset.values());
        response.setStatus(status);
        Servlets.forward(request, response, "admin-settings");
    }
}

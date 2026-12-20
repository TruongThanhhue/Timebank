package vn.edu.timebank.identity.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.timebank.identity.application.port.in.ProfileUseCase;
import vn.edu.timebank.identity.application.port.in.ProfileUseCase.CatalogItem;
import vn.edu.timebank.identity.application.port.in.ProfileUseCase.MyProfile;
import vn.edu.timebank.identity.application.port.in.ProfileUseCase.PublicProfile;

@RestController
@RequestMapping("/api/v1")
public class ProfileController {
    record UpdateRequest(String displayName, String bio, String preferredMode) {}
    record PreferencesRequest(String preferredSkill, boolean showEmployer) {}
    record SkillRequest(String skillCode, int level) {}

    private final ProfileUseCase profiles;

    public ProfileController(ProfileUseCase profiles) {
        this.profiles = profiles;
    }

    @GetMapping("/profile/me")
    public MyProfile me(Principal principal) {
        return profiles.me(UUID.fromString(principal.getName()));
    }

    @PutMapping("/profile/me")
    public MyProfile update(Principal principal, @RequestBody UpdateRequest body) {
        return profiles.update(UUID.fromString(principal.getName()),
                body.displayName(), body.bio(), body.preferredMode());
    }

    @PutMapping("/profile/me/preferences")
    public MyProfile preferences(Principal principal, @RequestBody PreferencesRequest body) {
        return profiles.preferences(UUID.fromString(principal.getName()), body.preferredSkill(), body.showEmployer());
    }

    @PostMapping("/profile/me/skills")
    public MyProfile declareSkill(Principal principal, @RequestBody SkillRequest body) {
        return profiles.declareSkill(UUID.fromString(principal.getName()), body.skillCode(), body.level());
    }

    @DeleteMapping("/profile/me/skills/{skillCode}")
    public MyProfile removeSkill(Principal principal, @PathVariable String skillCode) {
        return profiles.removeSkill(UUID.fromString(principal.getName()), skillCode);
    }

    @GetMapping("/profiles/{memberId}")
    public PublicProfile get(@PathVariable UUID memberId) {
        return profiles.get(memberId);
    }

    @GetMapping("/skills")
    public List<CatalogItem> catalog() {
        return profiles.catalog();
    }
}

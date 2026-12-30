package vn.edu.timebank.identity.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.identity.application.port.in.AdminTeamUseCase;
import vn.edu.timebank.identity.application.port.in.AdminTeamUseCase.Admin;
import vn.edu.timebank.identity.application.port.in.AdminTeamUseCase.Message;

@RestController
@RequestMapping("/api/v1/admin/accounts/admins")
@PreAuthorize("hasRole('ADMIN')")
public class AdminTeamController {
    private final AdminTeamUseCase team;

    public AdminTeamController(AdminTeamUseCase team) { this.team = team; }

    record Changes(String displayName, String bio) {}
    record Text(String text) {}

    @GetMapping
    public List<Admin> list(Principal user) {
        return team.list(UUID.fromString(user.getName()));
    }

    @GetMapping("/{id}")
    public Admin detail(Principal user, @PathVariable UUID id) {
        return team.detail(UUID.fromString(user.getName()), id);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void edit(Principal user, @PathVariable UUID id, @RequestBody Changes body) {
        team.edit(UUID.fromString(user.getName()), id, body.displayName(),body.bio());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(Principal user, @PathVariable UUID id) {
        team.remove(UUID.fromString(user.getName()), id);
    }

    @GetMapping("/{id}/messages")
    public List<Message> messages(Principal user, @PathVariable UUID id, @RequestParam(required=false) Long before) {
        return team.messages(UUID.fromString(user.getName()), id, before == null ? Long.MAX_VALUE : before);
    }

    @PostMapping("/{id}/messages")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void send(Principal user, @PathVariable UUID id, @RequestBody Text body) {
        team.send(UUID.fromString(user.getName()), id, body.text());
    }
}

package com.example.adplatform.controller;

import com.example.adplatform.service.MemberService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/members")
public class MemberController {

    private final MemberService members;

    public MemberController(MemberService members) {
        this.members = members;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String type, Model model) {
        checkType(type);
        model.addAttribute("type", type);
        model.addAttribute("rows", members.list(type));
        return "admin/members";
    }

    @PostMapping("/{id}/{action:enable|disable}")
    public String update(@PathVariable long id, @PathVariable String action,
                         @RequestParam(defaultValue = "") String type, RedirectAttributes attrs) {
        checkType(type);
        boolean enabled = action.equals("enable");
        String state = enabled ? "启用" : "停用";
        String msg = switch (members.setEnabled(id, enabled)) {
            case CHANGED -> "会员 #" + id + " 已" + state;
            case UNCHANGED -> "会员 #" + id + " 已处于" + state + "状态，无需重复操作";
            case MISSING -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        };
        if (!type.isEmpty()) {
            attrs.addAttribute("type", type);
        }
        attrs.addFlashAttribute("msg", msg);
        attrs.addFlashAttribute("savedId", id);
        return "redirect:/admin/members";
    }

    private static void checkType(String type) {
        if (!type.isEmpty() && !type.equals("ADVERTISER") && !type.equals("PUBLISHER")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }
}

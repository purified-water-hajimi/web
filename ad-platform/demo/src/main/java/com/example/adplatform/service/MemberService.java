package com.example.adplatform.service;

import java.util.List;

import com.example.adplatform.dto.MemberRow;
import com.example.adplatform.repository.MemberRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberService {

    public enum Result { CHANGED, UNCHANGED, MISSING }

    private final MemberRepo members;

    public MemberService(MemberRepo members) {
        this.members = members;
    }

    @Transactional(readOnly = true)
    public List<MemberRow> list(String type) {
        var rows = type.isEmpty() ? members.findAllByOrderByIdAsc() : members.findByTypeOrderByIdAsc(type);
        return rows.stream()
                .map(m -> new MemberRow(m.getId(), m.getName(), m.getType(), m.isEnabled()))
                .toList();
    }

    @Transactional
    public Result setEnabled(long id, boolean enabled) {
        if (members.setEnabled(id, enabled) == 1) {
            return Result.CHANGED;
        }
        return members.existsById(id) ? Result.UNCHANGED : Result.MISSING;
    }
}

package com.splitease.repository;
import com.splitease.model.Membership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MembershipRepository extends JpaRepository<Membership, Long> {

    //loading groups members in one query, join fetch or @entitygraph
    //loads each membership and its users in one query avoiding n+1 problem.

    @Query("select m from Membership m join fetch m.user where m.group.id=:groupId order by m.user.id")
    List<Membership> findByGroupIdWithUser(@Param("groupId") Long groupId);
}

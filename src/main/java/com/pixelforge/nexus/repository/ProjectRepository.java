package com.pixelforge.nexus.repository;

import com.pixelforge.nexus.model.Project;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends MongoRepository<Project, String> {
    List<Project> findByStatus(Project.Status status);
    List<Project> findByLeadId(String leadId);
    List<Project> findByMemberIdsContaining(String memberId);
    List<Project> findByStatusNot(Project.Status status);
    long countByStatus(Project.Status status);
}

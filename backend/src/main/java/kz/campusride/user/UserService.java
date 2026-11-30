package kz.campusride.user;

import java.util.List;
import kz.campusride.common.NotFoundException;
import kz.campusride.user.dto.UserDtos.FacultyResponse;
import kz.campusride.user.dto.UserDtos.PublicUserResponse;
import kz.campusride.user.dto.UserDtos.UpdateProfileRequest;
import kz.campusride.user.dto.UserDtos.UserResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Profile operations of the current user and public profiles of others.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final FacultyRepository facultyRepository;
    private final AuthService authService;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, FacultyRepository facultyRepository,
                       AuthService authService, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.facultyRepository = facultyRepository;
        this.authService = authService;
        this.userMapper = userMapper;
    }

    /**
     * Loads a user or fails with 404. Used by other modules to resolve the caller.
     *
     * @param id user id
     * @return user entity
     */
    @Transactional(readOnly = true)
    public User require(Long id) {
        return userRepository.findWithFacultyById(id)
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return userMapper.toResponse(require(userId));
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = require(userId);
        user.updateProfile(request.fullName().strip(), request.phone(), authService.findFaculty(request.facultyId()));
        return userMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    public PublicUserResponse publicProfile(Long userId) {
        return userMapper.toPublic(require(userId));
    }

    @Transactional(readOnly = true)
    public List<FacultyResponse> faculties() {
        return facultyRepository.findAllByOrderByNameKkAsc().stream().map(UserMapper::toFaculty).toList();
    }
}

package com.example.Ev_Station_Backend.Service.user;

import com.example.Ev_Station_Backend.entity.User;
import com.example.Ev_Station_Backend.Repository.BookingRepository;
import com.example.Ev_Station_Backend.Repository.ChargingStationRepository;
import com.example.Ev_Station_Backend.Repository.FavouriteRepository;
import com.example.Ev_Station_Backend.Repository.UserRepository;
import com.example.Ev_Station_Backend.dto.user.ProfileUpdateRequest;
import com.example.Ev_Station_Backend.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import com.example.Ev_Station_Backend.dto.user.UserCreateRequest;
import com.example.Ev_Station_Backend.dto.user.UserResponse;
import com.example.Ev_Station_Backend.Enum.Role;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final BookingRepository bookingRepository;
    private final ChargingStationRepository chargingStationRepository;
    private final FavouriteRepository favouriteRepository;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            BookingRepository bookingRepository,
            ChargingStationRepository chargingStationRepository,
            FavouriteRepository favouriteRepository) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.bookingRepository = bookingRepository;
        this.chargingStationRepository = chargingStationRepository;
        this.favouriteRepository = favouriteRepository;
    }

    @Transactional
    public User createUser(UserCreateRequest request) {

        String email = request.getEmail().trim();

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already registered"
            );
        }

        User user = new User();

        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setMobile(request.getMobile().trim());

        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        user.setRole(Role.USER);
        user.setAuthProvider("LOCAL");

        return userRepository.save(user);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<UserResponse> getAllUserResponses() {

        return userRepository.findAll()
                .stream()
                .map(user -> new UserResponse(
                        user.getId(),
                        user.getName(),
                        user.getEmail(),
                        user.getMobile(),
                        user.getRole()
                ))
                .toList();
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    @Transactional
    public void deleteUser(Long id) {
        deleteUser(id, null);
    }

    @Transactional
    public void deleteUser(Long id, String currentAdminEmail) {

        User user = userRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        if (currentAdminEmail != null
                && currentAdminEmail.equalsIgnoreCase(user.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You cannot delete your own admin account"
            );
        }

        if (user.getRole() == Role.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Admin accounts cannot be deleted"
            );
        }

        if (chargingStationRepository.findByOwner_Id(id).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete owner because a charging station is assigned. Unassign the station first"
            );
        }

        if (bookingRepository.existsByUserId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete user because booking records exist"
            );
        }

        favouriteRepository.deleteByUserId(id);
        userRepository.delete(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getProfileByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
        return toResponse(user);
    }

    @Transactional
    public UserResponse updateProfileByEmail(String email, ProfileUpdateRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        user.setName(request.getName().trim());
        user.setMobile(request.getMobile().trim());
        User saved = userRepository.save(user);
        return toResponse(saved);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getMobile(),
                user.getRole()
        );
    }
}
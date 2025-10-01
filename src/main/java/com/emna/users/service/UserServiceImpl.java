package com.emna.users.service;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID; 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.emna.users.entities.Role;
import com.emna.users.entities.User;
import com.emna.users.repos.RoleRepository;
import com.emna.users.repos.UserRepository;
import com.emna.users.service.exceptions.EmailAlreadyExistsException;
import com.emna.users.service.exceptions.ExpiredTokenException;
import com.emna.users.service.exceptions.InvalidTokenException;
import com.emna.users.service.register.RegistrationRequest;
import com.emna.users.service.register.VerificationToken;
import com.emna.users.service.register.VerificationTokenRepository;
import com.emna.users.util.EmailSender;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    UserRepository userRep;

    @Autowired
    RoleRepository roleRep;

    @Autowired
    BCryptPasswordEncoder bCryptPasswordEncoder;

    @Autowired
    VerificationTokenRepository verificationTokenRepo;

    @Autowired
    EmailSender emailSender;

    @Override
    public User saveUser(User user) {
        user.setPassword(bCryptPasswordEncoder.encode(user.getPassword()));
        return userRep.save(user);
    }

    @Override
    public User addRoleToUser(String username, String rolename) {
        User usr = userRep.findByUsername(username);
        Role r = roleRep.findByRole(rolename);
        usr.getRoles().add(r);
        return usr;
    }

    @Override
    public Role addRole(Role role) {
        return roleRep.save(role);
    }

    @Override
    public User findUserByUsername(String username) {
        return userRep.findByUsername(username);
    }

    @Override
    public List<User> findAllUsers() {
        return userRep.findAll(); // Vous avez cette méthode dans l'interface, assurez-vous de l'utiliser.
    }

    @Override
    public User registerUser(RegistrationRequest request) {
        Optional<User> optionalUser = userRep.findByEmail(request.getEmail());
        if (optionalUser.isPresent()) {
            throw new EmailAlreadyExistsException("Email déjà existant!");
        }

        User newUser = new User();
        newUser.setUsername(request.getUsername());
        newUser.setEmail(request.getEmail());
        newUser.setPassword(bCryptPasswordEncoder.encode(request.getPassword()));
        newUser.setEnabled(false); // Initialement désactivé, confirmation requise

        userRep.save(newUser); // Save the user *before* setting roles and generating token

        Role r = roleRep.findByRole("USER"); // Assurez-vous que le rôle "USER" existe dans la base de données
        List<Role> roles = new ArrayList<>();
        roles.add(r);
        newUser.setRoles(roles);
        userRep.save(newUser); // Save again to persist roles

        String token = UUID.randomUUID().toString(); // Generate the verification token
        VerificationToken verificationToken = new VerificationToken(token, newUser);
        verificationTokenRepo.save(verificationToken);

        sendEmailUser(newUser, token); // Utilisez le token généré comme code
        return newUser;
    }

    private String generateCode() {
        Random random = new Random();
        Integer code = 100000 + random.nextInt(900000);
        return code.toString();
    }

    @Override
    public void sendEmailUser(User user, String code) {
        String emailBody = "Bonjour " + "<h1>" + user.getUsername() + "</h1>"
                + " Votre code de validation est " + "<h1>" + code + "</h1>"
                + " Veuillez cliquer sur ce lien pour activer votre compte : http://votre_domaine/verify?token=" + code; // Remplacez votre_domaine
        emailSender.sendEmail(user.getEmail(), emailBody); // Utilisez user.getEmail()
    }

    @Override
    public User validateToken(String code) {
        VerificationToken token = verificationTokenRepo.findByToken(code);
        if (token == null) {
            throw new InvalidTokenException("Invalid Token !!!!!!!");
        }

        User user = token.getUser();
        Calendar calendar = Calendar.getInstance();

        if ((token.getExpirationTime().getTime() - calendar.getTime().getTime()) <= 0) {
            verificationTokenRepo.delete(token);
            throw new ExpiredTokenException("expired Token");
        }

        user.setEnabled(true);
        userRep.save(user); // Save the updated user
        verificationTokenRepo.delete(token); //supprimer le token apres validation
        return user;
    }
}
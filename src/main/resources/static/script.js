// =====================================================
// CLOUDSENTINEL LANDING PAGE
// =====================================================


// =====================================================
// LOGIN MODAL
// =====================================================

function showLogin() {

    document.getElementById("loginModal").style.display = "block";

}


function closeLogin() {

    document.getElementById("loginModal").style.display = "none";

}


// =====================================================
// REGISTER MODAL
// =====================================================

function showRegister() {

    document.getElementById("registerModal").style.display = "block";

}


function closeRegister() {

    document.getElementById("registerModal").style.display = "none";

}


// =====================================================
// CLOSE MODAL WHEN CLICKING OUTSIDE
// =====================================================

window.onclick = function(event) {

    const loginModal =
        document.getElementById("loginModal");

    const registerModal =
        document.getElementById("registerModal");


    if (event.target === loginModal) {

        closeLogin();

    }


    if (event.target === registerModal) {

        closeRegister();

    }

};


// =====================================================
// LOGIN
// =====================================================

document
    .getElementById("loginForm")
    .addEventListener("submit", async function(event) {

        event.preventDefault();


        const email =
            document.getElementById("loginEmail").value.trim();


        const password =
            document.getElementById("loginPassword").value;


        const message =
            document.getElementById("loginMessage");


        message.textContent = "Signing in...";

        message.style.color = "#2563eb";


        try {

            const response = await fetch("/auth/login", {

                method: "POST",

                headers: {

                    "Content-Type": "application/json"

                },

                body: JSON.stringify({

                    email: email,

                    password: password

                })

            });


            const result =
                await response.text();


            if (
                response.ok &&
                result !== "Invalid email or password"
            ) {

                // Store JWT
                localStorage.setItem(
                    "cloudsentinelToken",
                    result
                );


                message.textContent =
                    "Login successful!";

                message.style.color = "#039855";


                // Small delay so user sees success message
                setTimeout(function() {

                    window.location.href =
                        "/dashboard.html";

                }, 500);


            } else {

                message.textContent =
                    "Invalid email or password.";

                message.style.color = "#d92d20";

            }


        } catch (error) {

            console.error(
                "Login error:",
                error
            );


            message.textContent =
                "Unable to connect to the server.";

            message.style.color = "#d92d20";

        }

    });


// =====================================================
// REGISTER
// =====================================================

document
    .getElementById("registerForm")
    .addEventListener("submit", async function(event) {

        event.preventDefault();


        const name =
            document.getElementById("registerName").value.trim();


        const email =
            document.getElementById("registerEmail").value.trim();


        const password =
            document.getElementById("registerPassword").value;


        const message =
            document.getElementById("registerMessage");


        message.textContent =
            "Creating your account...";

        message.style.color =
            "#2563eb";


        try {

            const response = await fetch("/users", {

                method: "POST",

                headers: {

                    "Content-Type": "application/json"

                },

                body: JSON.stringify({

                    name: name,

                    email: email,

                    password: password,

                    role: "USER"

                })

            });


            if (response.ok) {

                message.textContent =
                    "Account created successfully!";

                message.style.color =
                    "#039855";


                document
                    .getElementById("registerForm")
                    .reset();


                // Open login after registration
                setTimeout(function() {

                    closeRegister();

                    showLogin();

                }, 800);


            } else {

                message.textContent =
                    "Registration failed.";

                message.style.color =
                    "#d92d20";

            }


        } catch (error) {

            console.error(
                "Registration error:",
                error
            );


            message.textContent =
                "Unable to connect to the server.";

            message.style.color =
                "#d92d20";

        }

    });


// =====================================================
// PROTECTED API TEST
// =====================================================

async function callProtectedAPI() {

    const token =
        localStorage.getItem(
            "cloudsentinelToken"
        );


    if (!token) {

        console.log(
            "No JWT token found."
        );

        return;

    }


    try {

        const response = await fetch(
            "/api/test",
            {

                method: "GET",

                headers: {

                    "Authorization":
                        "Bearer " + token

                }

            }
        );


        const result =
            await response.text();


        console.log(
            "Protected API response:",
            result
        );


    } catch (error) {

        console.error(
            "Protected API error:",
            error
        );

    }

}
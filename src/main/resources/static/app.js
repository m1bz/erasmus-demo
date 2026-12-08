document.addEventListener("DOMContentLoaded", () => {
  const form = document.getElementById("profile-form");
  if (!form) {
    return;
  }
  const cascadeFields = ["universityId", "facultyId", "programId", "studyYear", "academicYear"];
  for (const id of cascadeFields) {
    const field = document.getElementById(id);
    if (field) {
      field.addEventListener("change", () => {
        form.action = "/";
        form.submit();
      });
    }
  }
});

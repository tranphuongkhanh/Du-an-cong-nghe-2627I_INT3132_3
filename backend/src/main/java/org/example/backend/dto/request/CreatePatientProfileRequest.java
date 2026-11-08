package org.example.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.example.backend.enums.Gender;
import org.example.backend.enums.RelationshipType;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Yêu cầu thêm mới hồ sơ người thân")
public class CreatePatientProfileRequest {

    @NotNull(message = "Mối quan hệ không được để trống")
    @Schema(description = "Mối quan hệ với chủ tài khoản (CHILD, PARENT, SPOUSE, OTHER)", example = "CHILD")
    private RelationshipType relationship;

    @NotBlank(message = "Họ và tên không được để trống")
    @Size(max = 150, message = "Họ và tên tối đa 150 ký tự")
    @Schema(description = "Họ và tên người thân", example = "Nguyễn Văn B")
    private String fullName;

    @NotNull(message = "Ngày sinh không được để trống")
    @PastOrPresent(message = "Ngày sinh không thể ở tương lai")
    @Schema(description = "Ngày tháng năm sinh", example = "2015-05-20")
    private LocalDate dob;

    @Schema(description = "Giới tính (MALE, FEMALE, OTHER)", example = "MALE")
    private Gender gender;

    @Pattern(regexp = "^$|^0[0-9]{8,11}$", message = "Số điện thoại phải bắt đầu bằng 0, gồm 9 đến 12 chữ số")
    @Schema(description = "Số điện thoại liên hệ", example = "0901234567")
    private String phone;

    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
    @Schema(description = "Địa chỉ liên hệ", example = "Số 1 Đại Cồ Việt, Hai Bà Trưng, Hà Nội")
    private String address;

    @Size(max = 20, message = "Số CCCD/CMND tối đa 20 ký tự")
    @Schema(description = "Số CCCD/CMND", example = "001200001234")
    private String idNumber;

    @Size(max = 20, message = "Số thẻ BHYT tối đa 20 ký tự")
    @Schema(description = "Mã số bảo hiểm y tế", example = "DN4010123456789")
    private String insuranceNo;

    @Size(max = 5, message = "Nhóm máu tối đa 5 ký tự")
    @Schema(description = "Nhóm máu", example = "O+")
    private String bloodType;

    @Schema(description = "Thông tin dị ứng", example = "Dị ứng kháng sinh penicillin")
    private String allergies;

    @Schema(description = "Tiền sử bệnh lý", example = "Hen phế quản")
    private String medicalHistory;
}


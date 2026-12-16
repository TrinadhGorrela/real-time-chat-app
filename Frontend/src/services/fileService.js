import api from "./api";

const fileService = {
  async uploadFile(file) {
    const formData = new FormData();
    formData.append("file", file);

    const response = await api.post("/files/upload", formData, {
      timeout: 300000,
    });
    return response.data;
  },
};

export default fileService;

export interface UploadedAiImage {
  data: {
    resourceUrl: string;
  };
}

export const uploadImageToOss = async (_file: File, _bizDir = 'common'): Promise<UploadedAiImage> => {
  throw new Error('当前 AI 对话暂不支持图片上传');
};

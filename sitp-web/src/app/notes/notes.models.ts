export interface ChapterNote {
  id: number;
  chapterId: number;
  body: string;
  timestampSeconds: number | null;
  createdAt: string;
  updatedAt: string;
}

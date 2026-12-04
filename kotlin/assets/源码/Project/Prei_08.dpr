program Prei_08;

uses
  Forms,
  Rei_08 in 'REI_08.PAS' {Rei40_08};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_08, Rei40_08);
  Application.Run;
end.
